import { RoomBookingInfo } from '@open-event/portal'
import { findConflict, getProgress } from './group-appointment.util'

const booking = (id: number, from: string, to: string, status = 'CONFIRMED') => ({ id, start: `2027-01-09T${from}:00`, finish: `2027-01-09T${to}:00`, status }) as RoomBookingInfo
const find = (bookings: RoomBookingInfo[], own?: number) => findConflict(bookings, '2027-01-09T10:00:00', '2027-01-09T12:00:00', own)?.id

describe('findConflict', () => {
  it('finds overlapping bookings only', () => {
    expect(find([booking(1, '08:00', '10:00'), booking(2, '12:00', '13:00')])).toBeUndefined()
    expect(find([booking(1, '08:00', '10:01')])).toBe(1)
    expect(find([booking(1, '10:30', '11:00')])).toBe(1)
  })

  it('ignores requests and the own booking', () => {
    expect(find([booking(1, '10:00', '12:00', 'REQUESTED')])).toBeUndefined()
    expect(find([booking(1, '10:00', '12:00')], 1)).toBeUndefined()
  })
})

describe('getProgress', () => {
  it('never exceeds 100 percent', () => {
    expect(getProgress(0, 6)).toBe(0)
    expect(getProgress(2, 6)).toBe(33)
    expect(getProgress(8, 6)).toBe(100)
  })
})
