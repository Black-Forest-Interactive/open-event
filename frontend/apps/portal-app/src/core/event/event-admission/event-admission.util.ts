import { Ticket } from '@open-event/core'

const MAX_RESULTS = 20

export function searchTickets(tickets: Ticket[], query: string): Ticket[] {
  const text = query.trim().toLowerCase()
  if (!text) return []
  const matching = tickets.filter((t) => t.name.toLowerCase().includes(text) || t.code.toLowerCase().includes(text))
  const bookings = new Set(matching.filter((t) => t.name.toLowerCase().includes(text)).map((t) => t.participantId))
  return tickets.filter((t) => matching.includes(t) || (t.participantId !== null && t.status === 'VALID' && !t.name && bookings.has(t.participantId))).slice(0, MAX_RESULTS)
}

export function getPercentage(checkedIn: number, valid: number): number {
  return valid > 0 ? Math.round((checkedIn / valid) * 100) : 0
}
