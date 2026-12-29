import { AccountInfo } from '../account'
import { Participant } from '../participant'
import { Ticket } from './ticket.api'

export type TicketState = 'CHECKED_IN' | 'VALID' | 'CANCELED' | 'REVOKED'

export interface TicketRow {
  ticket: Ticket
  state: TicketState
  bookedBy: AccountInfo | undefined
}

export interface TicketStatistic {
  issued: number
  checkedIn: number
  open: number
  canceled: number
  revoked: number
  waiting: number
}

export function toLocalDate(timestamp: string): Date {
  return new Date(/(Z|[+-]\d{2}:\d{2})$/.test(timestamp) ? timestamp : timestamp + 'Z')
}

export function getTicketState(ticket: Ticket): TicketState {
  return ticket.status === 'VALID' && ticket.checkedIn ? 'CHECKED_IN' : ticket.status
}

export function getTicketRows(tickets: Ticket[], participants: Participant[]): TicketRow[] {
  const authors = new Map(participants.map((p) => [p.id, p.author]))
  return tickets.map((ticket) => ({ ticket, state: getTicketState(ticket), bookedBy: ticket.participantId === null ? undefined : authors.get(ticket.participantId) }))
}

export function getTicketStatistic(rows: TicketRow[], participants: Participant[]): TicketStatistic {
  const count = (state: TicketState) => rows.filter((r) => r.state === state).length
  const checkedIn = count('CHECKED_IN')
  const open = count('VALID')
  return {
    issued: checkedIn + open,
    checkedIn,
    open,
    canceled: count('CANCELED'),
    revoked: count('REVOKED'),
    waiting: participants.filter((p) => p.waitingList).reduce((sum, p) => sum + p.size, 0)
  }
}
