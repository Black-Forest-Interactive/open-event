import { EventPlaceInfo, SeatReservation } from '@open-event/core'
import { assignColors, getSummary, setStanding, toggleRow, toggleSeat, toPlaceRequest, withoutReservations } from './event-reservation.util'

jest.mock('keycloak-js', () => ({}))
jest.mock('keycloak-angular', () => ({ createAuthGuard: () => () => true }))

const place = (seatId: number | null, blockId = 1) => ({ blockId, seatId })
const group = (id: number, ...places: SeatReservation['places']): SeatReservation => ({ id, name: `Gruppe ${id}`, amount: 4, places })
const seatIds = (groups: SeatReservation[]) => groups.map((g) => g.places.map((p) => p.seatId))

describe('event reservation', () => {
  it('moves a seat between groups and takes it away again', () => {
    const moved = toggleSeat([group(1, place(11)), group(2)], 2, place(11))
    expect(seatIds(moved)).toEqual([[], [11]])
    expect(seatIds(toggleSeat(moved, 2, place(11)))).toEqual([[], []])
  })

  it('toggles a row without the seats of other groups', () => {
    const row = [place(11), place(12), place(13)]
    const filled = toggleRow([group(1, place(11)), group(2, place(12))], 2, row)
    expect(seatIds(filled)).toEqual([[11], [12, 13]])
    expect(seatIds(toggleRow(filled, 2, row))).toEqual([[11], []])
  })

  it('creates the request with standing places', () => {
    const [changed] = setStanding([group(1, place(11), place(null, 3))], 1, 3, 2)
    expect(toPlaceRequest(changed)).toEqual({ seatIds: [11], standing: [{ blockId: 3, amount: 2 }] })
    expect(toPlaceRequest(setStanding([changed], 1, 3, 0)[0]).standing).toEqual([])
  })

  it('summarizes the places', () => {
    const seats = [11, 12, 13, 14].map((id) => ({ id, type: id === 14 ? 'USHER' : 'BOOKABLE' }))
    const info = {
      plan: {
        blocks: [
          { id: 1, type: 'SEATED', seats },
          { id: 3, type: 'STANDING', capacity: 5, seats: [] }
        ]
      },
      occupied: [
        { seatId: 11, state: 'RESERVED' },
        { seatId: 12, state: 'TAKEN' }
      ],
      standing: [{ blockId: 3, capacity: 5, free: 2 }]
    } as unknown as EventPlaceInfo
    const groups = [group(1, place(11), place(null, 3))]
    expect(getSummary(withoutReservations(info, groups), groups)).toEqual({ total: 8, booked: 3, reserved: 2, free: 3 })
  })

  it('keeps the colors of the groups', () => {
    const colors = assignColors([group(1), group(2), group(3)], new Map())
    expect([...assignColors([group(2), group(3), group(4)], colors)]).toEqual([
      [2, 1],
      [3, 2],
      [4, 0]
    ])
  })
})
