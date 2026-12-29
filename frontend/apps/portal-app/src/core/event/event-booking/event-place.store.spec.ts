import { HttpErrorResponse } from '@angular/common/http'
import { TestBed } from '@angular/core/testing'
import { TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { EventPlaceInfo, SeatHoldRequest } from '@open-event/core'
import { countFreeSeats, EVENT_PLACE_API, EventPlaceStore, getPlaceModes, getSeatName, getSeatRows, withoutHold } from '@open-event/ui'
import { of, throwError } from 'rxjs'

jest.mock('keycloak-js', () => ({}))
jest.mock('keycloak-angular', () => ({ createAuthGuard: () => () => true }))

const seat = (id: number, rowLabel: string, seatNumber: number, type = 'BOOKABLE') => ({ id, rowLabel, seatNumber, type, posX: null, posY: null })
const info = {
  seatSelection: 'OPTIONAL',
  plan: {
    blocks: [
      { id: 1, type: 'SEATED', name: 'Mitte', seats: [seat(11, 'A', 1), seat(12, 'A', 2), seat(13, 'B', 1, 'WHEELCHAIR'), seat(14, 'B', 2, 'USHER')] },
      { id: 2, type: 'SEATED', name: 'Empore', seats: [seat(21, '1', 4)] },
      { id: 3, type: 'STANDING', name: 'Hinten', seats: [] }
    ]
  },
  occupied: [{ seatId: 12, state: 'RESERVED' }],
  standing: [{ blockId: 3, capacity: 5, free: 2 }]
} as unknown as EventPlaceInfo

describe('seat map', () => {
  it('offers the kinds of places of the plan', () => {
    expect(getPlaceModes(info)).toEqual(['SEAT', 'FREE', 'STANDING'])
    expect(getPlaceModes({ ...info, seatSelection: 'REQUIRED', standing: [] })).toEqual(['SEAT'])
  })

  it('marks and names the seats', () => {
    expect(getSeatRows(info, info.plan.blocks[0], [11]).map((r) => [r.label, r.seats.map((s) => s.mark)])).toEqual([
      ['A', ['mine', 'reserved']],
      ['B', ['wheelchair', 'usher']]
    ])
    expect([getSeatName(info, 13), getSeatName(info, 21), countFreeSeats(info)]).toEqual(['Mitte B1', 'Empore 1/4', 3])
  })

  it('does not count own places as taken', () => {
    const own = withoutHold(info, {
      token: 't',
      expires: '',
      secondsLeft: 9,
      places: [
        { blockId: 1, seatId: 12 },
        { blockId: 3, seatId: null }
      ]
    })
    expect([own.occupied, own.standing[0].free]).toEqual([[], 3])
  })
})

describe('EventPlaceStore', () => {
  const service = { getInfo: jest.fn(), hold: jest.fn(), release: jest.fn() }
  const toast = { error: jest.fn() }
  const settle = () => jest.advanceTimersByTimeAsync(0)
  let store: EventPlaceStore

  beforeEach(async () => {
    jest.useFakeTimers()
    jest.resetAllMocks()
    sessionStorage.clear()
    service.getInfo.mockReturnValue(of(info))
    service.release.mockReturnValue(of({}))
    service.hold.mockImplementation((_: string, r: SeatHoldRequest) => {
      const places = [...r.seatIds.map((seatId) => ({ blockId: 1, seatId })), ...r.standing.flatMap((s) => Array.from({ length: s.amount }, () => ({ blockId: s.blockId, seatId: null })))]
      return of({ hold: { token: 't', expires: '', secondsLeft: 300, places }, unavailableSeatIds: [], unavailableBlockIds: [] })
    })
    TestBed.configureTestingModule({
      providers: [
        EventPlaceStore,
        { provide: EVENT_PLACE_API, useValue: service },
        { provide: HotToastService, useValue: toast },
        { provide: TranslateService, useValue: { get: (key: string) => of(key) } }
      ]
    })
    store = TestBed.inject(EventPlaceStore)
    store.setCount(2)
    await store.load('7')
    await settle()
  })

  afterEach(() => jest.useRealTimers())

  it('holds the selection and is complete with one place per ticket', async () => {
    store.toggle(11)
    await settle()
    expect([store.complete(), store.getToken()]).toEqual([false, 't'])
    store.toggle(13)
    await settle()
    expect(store.complete()).toBe(true)
    expect(store.names()).toEqual(['Mitte A1', 'Mitte B1'])
    store.toggle(21)
    await settle()
    expect(service.hold).toHaveBeenLastCalledWith('7', { token: 't', seatIds: [13, 21], standing: [] })
    store.setCount(1)
    await settle()
    expect(store.names()).toEqual(['Mitte B1'])
    expect(store.complete()).toBe(true)
  })

  it('drops a seat that somebody else got first', async () => {
    store.toggle(11)
    await settle()
    service.hold.mockReturnValueOnce(of({ hold: { token: 't', expires: '', secondsLeft: 200, places: [{ blockId: 1, seatId: 11 }] }, unavailableSeatIds: [13], unavailableBlockIds: [] }))
    store.toggle(13)
    await settle()
    expect(store.selected()).toEqual([11])
    expect(toast.error).toHaveBeenCalledWith('ticket.place.message.seatTaken')
    expect(service.getInfo).toHaveBeenCalledTimes(2)
  })

  it('releases the places after the time and not while booking', async () => {
    store.setMode('STANDING')
    await settle()
    expect([store.complete(), store.names()]).toEqual([true, ['Hinten', 'Hinten']])
    store.pause()
    await jest.advanceTimersByTimeAsync(301000)
    expect(store.complete()).toBe(true)
    await store.resume()
    expect(store.complete()).toBe(true)
    await jest.advanceTimersByTimeAsync(301000)
    expect([store.complete(), store.getToken()]).toEqual([false, null])
    expect(toast.error).toHaveBeenCalledWith('ticket.place.message.expired')
  })

  it('gives the places back for free seating and when leaving', async () => {
    store.toggle(11)
    await settle()
    store.setMode('FREE')
    await settle()
    expect([service.release.mock.calls.length, store.complete(), store.getToken()]).toEqual([1, true, null])
    store.setMode('SEAT')
    store.toggle(11)
    await settle()
    TestBed.resetTestingModule()
    await settle()
    expect(service.release).toHaveBeenCalledTimes(2)
  })

  it('gives the places back after the page was reloaded', async () => {
    sessionStorage.setItem('event.place.hold', '5:old')
    await store.load('7')
    expect(service.release).toHaveBeenCalledWith('5', 'old')
    expect(sessionStorage.getItem('event.place.hold')).toBeNull()
  })

  it('knows events without a plan and failed requests', async () => {
    service.getInfo.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 404 })))
    await store.load('7')
    await settle()
    expect([store.info(), store.failed(), store.complete()]).toEqual([undefined, false, true])
    service.getInfo.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })))
    await store.load('7')
    await settle()
    expect([store.failed(), store.complete()]).toEqual([true, false])
  })
})
