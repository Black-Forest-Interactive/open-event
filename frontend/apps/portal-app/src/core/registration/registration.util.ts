import { Participant, RegistrationInfo } from '@open-event/core'

const DEFAULT_TICKET_LIMIT = 10

export function getTicketLimit(info: RegistrationInfo | undefined): number | undefined {
  return info?.registration.ticketsEnabled ? (info.ticketSettings?.maxPerRegistration ?? undefined) : undefined
}

export function getRemainingPlaces(info: RegistrationInfo | undefined, participantId?: number): number {
  if (!info) return 0
  const taken = info.participants.filter((p) => !p.waitingList && p.id !== participantId).reduce((sum, p) => sum + p.size, 0)
  return Math.max(0, info.registration.maxGuestAmount - info.heldPlaces - taken)
}

export function getMaxTickets(info: RegistrationInfo | undefined): number {
  return Math.max(1, Math.min(info?.registration.maxGuestAmount ?? 1, getTicketLimit(info) ?? DEFAULT_TICKET_LIMIT))
}

export function needsWaitingList(info: RegistrationInfo, size: number, participant?: Participant): boolean {
  if (participant && !participant.waitingList && size <= participant.size) return false
  const requested = info.participants.filter((p) => !participant || p.id !== participant.id).reduce((sum, p) => sum + p.size, 0)
  return size > info.registration.maxGuestAmount - info.heldPlaces - requested
}
