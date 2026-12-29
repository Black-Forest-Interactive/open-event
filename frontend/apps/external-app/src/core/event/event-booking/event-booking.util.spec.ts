import { PublicEvent } from '@open-event/external'
import { getAdmissionTime, getMaxTickets, isSoldOut, needsWaitingList } from './event-booking.util'

const event = (values: Partial<PublicEvent>) =>
  ({
    start: '2027-07-15T18:00:00',
    ticketsEnabled: true,
    waitingListAllowed: true,
    maxGuestAmount: 20,
    maxPerRegistration: null,
    admissionMinutes: null,
    remainingSpace: 5,
    amountOnWaitingList: 0,
    ...values
  }) as PublicEvent

describe('ticket booking of guests without account', () => {
  it('limits the number of tickets', () => {
    expect([getMaxTickets(event({})), getMaxTickets(event({ maxPerRegistration: 4 })), getMaxTickets(event({ maxGuestAmount: 3 }))]).toEqual([10, 4, 3])
  })

  it('queues behind waiting guests', () => {
    expect([needsWaitingList(event({}), 5), needsWaitingList(event({}), 6), needsWaitingList(event({ amountOnWaitingList: 5 }), 1)]).toEqual([false, true, true])
  })

  it('is only sold out without a waiting list', () => {
    const full = { remainingSpace: 0 }
    expect([isSoldOut(event(full)), isSoldOut(event({ ...full, waitingListAllowed: false })), isSoldOut(event({ waitingListAllowed: false }))]).toEqual([false, true, false])
  })

  it('shows the admission time', () => {
    expect([getAdmissionTime(event({})), getAdmissionTime(event({ admissionMinutes: 30 })), getAdmissionTime(event({ admissionMinutes: 30, ticketsEnabled: false }))]).toEqual([
      undefined,
      '17:30',
      undefined
    ])
  })
})
