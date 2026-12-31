import { EventVenueOption, SeatSelection } from '@open-event/core'
import { EventLocationValue, getMode, getSeatSelection, isOverbooked, toEventVenueChangeRequest } from '@open-event/ui'

jest.mock('keycloak-js', () => ({}))
jest.mock('keycloak-angular', () => ({ createAuthGuard: () => () => true }))

describe('seat selection', () => {
  const venue = { venue: { id: 1 }, layouts: [{ id: 11 }], capacities: [{ layoutId: 11, seats: 6, standing: 2 }], groups: [{ id: 3 }] } as EventVenueOption
  const location = { addressMode: 'venue', venue, layoutId: 11, groupId: null } as EventLocationValue
  const registration = (seatSelection: SeatSelection, maxGuestAmount = 8, ticketsEnabled = true) => ({ seatSelection, maxGuestAmount, ticketsEnabled })

  it('needs tickets, a venue and a layout', () => {
    expect(getSeatSelection(location, registration('REQUIRED'))).toBe('REQUIRED')
    expect(getSeatSelection(location, registration('REQUIRED', 8, false))).toBe('OFF')
    expect(getSeatSelection({ ...location, layoutId: null }, registration('REQUIRED'))).toBe('OFF')
    expect(getSeatSelection({ ...location, layoutId: 12 }, registration('REQUIRED'))).toBe('OFF')
    expect(getSeatSelection({ ...location, addressMode: 'saved' }, registration('REQUIRED'))).toBe('OFF')
    expect([registration('OFF', 8, false), registration('OFF'), registration('OPTIONAL')].map((r) => getMode(location, r))).toEqual(['open', 'enabled', 'places'])
  })

  it('limits the guests only if a place is required', () => {
    expect([registration('REQUIRED'), registration('REQUIRED', 9), registration('OPTIONAL', 9)].map((r) => isOverbooked(location, r))).toEqual([false, true, false])
  })

  it('is sent with the venue', () => {
    expect(toEventVenueChangeRequest(location, registration('OPTIONAL'))).toEqual({ venueId: 1, layoutId: 11, groupId: 3, seatSelection: 'OPTIONAL', setupMinutes: 0, teardownMinutes: 0 })
    expect(toEventVenueChangeRequest({ ...location, setupMinutes: 60, teardownMinutes: 30 }, registration('OFF'))).toMatchObject({ setupMinutes: 60, teardownMinutes: 30 })
    expect(toEventVenueChangeRequest({ ...location, addressMode: 'new' }, registration('OPTIONAL'))).toBeNull()
  })
})
