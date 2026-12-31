import { Participant, RegistrationInfo } from '@open-event/core'
import { getMaxTickets, getRemainingPlaces, getTicketLimit, needsWaitingList } from './registration.util'

const info = (maxGuestAmount: number, limit: number | null, participants: Partial<Participant>[] = [], ticketsEnabled = true, heldPlaces = 0) =>
  ({ registration: { maxGuestAmount, ticketsEnabled }, participants, ticketSettings: { maxPerRegistration: limit }, heldPlaces }) as RegistrationInfo

describe('ticket booking', () => {
  it('limits the number of tickets', () => {
    expect([getMaxTickets(info(20, 4)), getMaxTickets(info(3, 4)), getMaxTickets(info(20, null)), getMaxTickets(undefined)]).toEqual([4, 3, 10, 1])
    expect([getTicketLimit(info(20, 4)), getTicketLimit(info(20, null)), getTicketLimit(info(20, 4, [], false))]).toEqual([4, undefined, undefined])
  })

  it('queues behind waiting guests', () => {
    const registration = info(5, 4, [
      { id: 1, size: 3, waitingList: false },
      { id: 2, size: 4, waitingList: true }
    ])
    expect([getRemainingPlaces(registration), getRemainingPlaces(registration, 1)]).toEqual([2, 5])
    expect(needsWaitingList(registration, 1)).toBe(true)
    expect([needsWaitingList(info(5, 4, [{ size: 3 }]), 2), needsWaitingList(info(5, 4, [{ size: 3 }]), 3)]).toEqual([false, true])
  })

  it('does not send guests back to the waiting list', () => {
    const [accepted, waiting] = [
      { id: 1, size: 3, waitingList: false },
      { id: 2, size: 1, waitingList: true }
    ] as Participant[]
    const registration = info(5, null, [accepted, waiting])
    expect([2, 3, 4, 5].map((size) => needsWaitingList(registration, size, accepted))).toEqual([false, false, false, true])
    expect([1, 2, 3].map((size) => needsWaitingList(registration, size, waiting))).toEqual([false, false, true])
  })

  it('leaves out held places', () => {
    const registration = info(5, 4, [{ id: 1, size: 2 }], true, 2)
    expect(getRemainingPlaces(registration)).toBe(1)
    expect([needsWaitingList(registration, 1), needsWaitingList(registration, 2)]).toEqual([false, true])
  })
})
