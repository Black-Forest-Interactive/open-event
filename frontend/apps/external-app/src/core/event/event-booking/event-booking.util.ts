import { PublicEvent } from '@open-event/external'
import { DateTime } from 'luxon'

const DEFAULT_TICKET_LIMIT = 10

export function getMaxTickets(event: PublicEvent): number {
  return Math.max(1, Math.min(event.maxGuestAmount, event.maxPerRegistration ?? DEFAULT_TICKET_LIMIT))
}

export function needsWaitingList(event: PublicEvent, size: number): boolean {
  return size > event.remainingSpace - event.amountOnWaitingList
}

export function isSoldOut(event: PublicEvent): boolean {
  return event.ticketsEnabled && !event.waitingListAllowed && needsWaitingList(event, 1)
}

export function getAdmissionTime(event: PublicEvent): string | undefined {
  if (!event.ticketsEnabled || event.admissionMinutes == null) return undefined
  return DateTime.fromISO(event.start).minus({ minutes: event.admissionMinutes }).toFormat('HH:mm')
}
