import { TestBed } from '@angular/core/testing'
import { TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Event, EventChangeRequest, EventVenueChangeRequest, EventVenueInfo } from '@open-event/core'
import { EventService, VenueService } from '@open-event/portal'
import { RoomOccupiedError } from '@open-event/ui'
import { firstValueFrom, Observable, of, throwError } from 'rxjs'
import { DashboardService } from '../../shared/dashboard/dashboard.service'
import { EventVenueService } from './event-venue.service'

jest.mock('keycloak-js', () => ({}))
jest.mock('keycloak-angular', () => ({ createAuthGuard: () => () => true }))

describe('EventVenueService', () => {
  const event = { id: 7 } as Event
  const request = { title: 'Konzert', start: '2027-01-15T18:00:00', finish: '2027-01-15T20:00:00' } as EventChangeRequest
  const assigned = {
    venue: { id: 1 },
    layout: { id: 11 },
    seatSelection: 'OFF',
    placesBooked: true,
    setupMinutes: 0,
    teardownMinutes: 0,
    booking: { id: 21, groupId: 3, start: request.start, finish: request.finish }
  } as EventVenueInfo
  let calls: string[]
  let toast: { error: jest.Mock }
  let venueService: { [name: string]: jest.Mock }
  let active: boolean
  let available: boolean
  let service: EventVenueService

  const log = <T>(name: string, result: Observable<T>) =>
    jest.fn(() => {
      calls.push(name)
      return result
    })

  beforeEach(() => {
    calls = []
    active = true
    available = true
    toast = { error: jest.fn() }
    venueService = {
      getAvailability: jest.fn(() => of({ available })),
      getOptions: log('options', of([])),
      getByEvent: log('get', of(assigned)),
      assign: log('assign', of(assigned)),
      revoke: log('revoke', of(assigned))
    }
    TestBed.configureTestingModule({
      providers: [
        { provide: EventService, useValue: { create: log('create', of(event)), update: log('update', of(event)) } },
        { provide: VenueService, useValue: venueService },
        { provide: DashboardService, useValue: { isModuleActive: () => active } },
        { provide: TranslateService, useValue: { get: (key: string) => of(key) } },
        { provide: HotToastService, useValue: toast }
      ]
    })
    service = TestBed.inject(EventVenueService)
  })

  it('assigns the venue after the event has been created', async () => {
    await firstValueFrom(service.create({ request, venue: new EventVenueChangeRequest(1, 11, 3, 'OFF') }))
    expect(calls).toEqual(['create', 'assign'])
    expect(venueService['assign']).toHaveBeenCalledWith(7, { venueId: 1, layoutId: 11, groupId: 3, seatSelection: 'OFF', setupMinutes: 0, teardownMinutes: 0 })
  })

  it('keeps the event if the venue cannot be assigned', async () => {
    venueService['assign'].mockReturnValue(throwError(() => ({ status: 400 })))
    expect(await firstValueFrom(service.create({ request, venue: new EventVenueChangeRequest(1, null, 3, 'OFF') }))).toBe(event)
    expect(toast.error).toHaveBeenCalledWith('event.message.venueFailed')
  })

  it('removes the venue before the new address is saved', async () => {
    await firstValueFrom(service.update(7, { request, venue: null, assigned }))
    expect(calls).toEqual(['revoke', 'update'])
  })

  it('ignores an already removed venue but no other error', async () => {
    venueService['revoke'].mockReturnValue(throwError(() => ({ status: 404 })))
    expect(await firstValueFrom(service.update(7, { request, venue: null, assigned }))).toBe(event)
    venueService['revoke'].mockReturnValue(throwError(() => ({ status: 500 })))
    await expect(firstValueFrom(service.update(7, { request, venue: null, assigned }))).rejects.toEqual({ status: 500 })
  })

  it('only assigns on a change', async () => {
    await firstValueFrom(service.update(7, { request, venue: new EventVenueChangeRequest(1, 11, 3, 'OFF'), assigned }))
    await firstValueFrom(service.update(7, { request, venue: null, assigned: null }))
    expect(calls).toEqual(['update', 'update'])
    await firstValueFrom(service.update(7, { request, venue: new EventVenueChangeRequest(1, null, 3, 'OFF'), assigned }))
    expect(calls).toEqual(['update', 'update', 'update', 'assign'])
  })

  it('copies only selectable venues', async () => {
    expect(await firstValueFrom(service.getSelectableEventVenue(7))).toBeNull()
    venueService['getOptions'].mockReturnValue(of([{ venue: { id: 1 } }]))
    expect(await firstValueFrom(service.getSelectableEventVenue(7))).toEqual({ ...assigned, placesBooked: false })
  })

  it('does not ask for venues without the site module', async () => {
    active = false
    expect(await firstValueFrom(service.getVenueOptions())).toEqual([])
    expect(await firstValueFrom(service.getEventVenue(7))).toBeNull()
    expect(calls).toEqual([])
  })

  it('saves nothing if the room is occupied', async () => {
    const venue = new EventVenueChangeRequest(1, 11, 3, 'OFF')
    available = false
    await expect(firstValueFrom(service.create({ request, venue }))).rejects.toBeInstanceOf(RoomOccupiedError)
    await expect(firstValueFrom(service.update(7, { request, venue, assigned }))).rejects.toBeInstanceOf(RoomOccupiedError)
    expect(calls).toEqual([])
    expect(venueService['getAvailability']).toHaveBeenLastCalledWith(venue, request.start, request.finish, 7)
    expect(service.getErrorKey(new RoomOccupiedError(), 'other')).toBe('event.message.roomOccupied')
  })

  it('saves if the availability is unknown', async () => {
    venueService['getAvailability'].mockReturnValue(throwError(() => ({ status: 404 })))
    await firstValueFrom(service.create({ request, venue: new EventVenueChangeRequest(1, 11, 3, 'OFF') }))
    expect(calls).toEqual(['create', 'assign'])
  })

  it('keeps an adopted booking as long as it covers the event', async () => {
    const adopted = { ...assigned, bookingAdopted: true, booking: { ...assigned.booking, start: '2027-01-15T16:00:00' } } as EventVenueInfo
    const venue = new EventVenueChangeRequest(2, null, 3, 'OFF')
    await firstValueFrom(service.update(7, { request, venue, assigned: adopted }))
    expect(calls).toEqual(['update', 'assign'])
    calls = []
    await firstValueFrom(service.update(7, { request: { ...request, start: '2027-01-15T15:00:00' }, venue, assigned: adopted }))
    expect(calls).toEqual(['revoke', 'update', 'assign'])
  })

  it('assigns again if the group changes', async () => {
    await firstValueFrom(service.update(7, { request, venue: new EventVenueChangeRequest(1, 11, 4, 'OFF'), assigned }))
    expect(calls).toEqual(['update', 'assign'])
  })

  it('assigns again if the seat selection changes', async () => {
    await firstValueFrom(service.update(7, { request, venue: new EventVenueChangeRequest(1, 11, 3, 'REQUIRED'), assigned }))
    expect(calls).toEqual(['update', 'assign'])
  })

  it('books the same venue again', async () => {
    const running = { ...event, start: request.start, finish: request.finish } as Event
    expect(await firstValueFrom(service.rebook(running, assigned))).toBe(assigned)
    expect(venueService['assign']).toHaveBeenCalledWith(7, { venueId: 1, layoutId: 11, groupId: 3, seatSelection: 'OFF', setupMinutes: 0, teardownMinutes: 0 })
    calls = []
    available = false
    await expect(firstValueFrom(service.rebook(running, assigned))).rejects.toBeInstanceOf(RoomOccupiedError)
    expect(calls).toEqual([])
  })

  it('releases the old room first if venue and time change', async () => {
    const venue = new EventVenueChangeRequest(2, null, 3, 'OFF')
    await firstValueFrom(service.update(7, { request, venue, assigned }))
    expect(calls).toEqual(['update', 'assign'])
    calls = []
    await firstValueFrom(service.update(7, { request: { ...request, start: '2027-01-15T17:00:00' }, venue, assigned }))
    expect(calls).toEqual(['revoke', 'update', 'assign'])
  })
})
