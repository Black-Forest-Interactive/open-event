import { DateTime } from 'luxon'
import { getAdmissionTime, isTicketCancelable } from './event-tickets.util'

const event = { start: '2027-07-10T18:00:00' }
const settings = { waitingList: true, cancelMinutes: 120, admissionMinutes: 30 }

describe('event tickets', () => {
  it('allows canceling until the deadline in the time zone of the event', () => {
    expect(isTicketCancelable(event, settings, DateTime.fromISO('2027-07-10T14:00:00Z'))).toBe(true)
    expect(isTicketCancelable(event, settings, DateTime.fromISO('2027-07-10T14:01:00Z'))).toBe(false)
  })

  it('allows canceling until the start without lead time', () => {
    expect(isTicketCancelable(event, { ...settings, cancelMinutes: 0 }, DateTime.fromISO('2027-07-10T16:00:00Z'))).toBe(true)
    expect(isTicketCancelable(event, { ...settings, cancelMinutes: null }, DateTime.fromISO('2027-01-01T00:00:00Z'))).toBe(false)
  })

  it('calculates the admission time', () => {
    expect(getAdmissionTime(event, settings)).toBe('17:30')
    expect(getAdmissionTime(event, { ...settings, admissionMinutes: null })).toBeUndefined()
    expect(getAdmissionTime(event, undefined)).toBeUndefined()
  })
})
