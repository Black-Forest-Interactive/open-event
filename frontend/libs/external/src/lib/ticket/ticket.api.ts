import { TicketPlace } from '@open-event/core'

export interface PublicTicket {
  id: number
  code: string
  name: string
  checkedIn: boolean
  place: TicketPlace | null
}

export interface PublicTicketBooking {
  title: string
  start: string
  finish: string
  cancelable: boolean
  tickets: PublicTicket[]
}

export class PublicTicketCancelRequest {
  constructor(public ticketIds: number[]) {}
}
