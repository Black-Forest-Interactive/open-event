import { Participant, ParticipantDetails } from '../participant/participant.api'
import { TicketSettings } from '../ticket/ticket.api'

export interface Registration {
  id: number
  maxGuestAmount: number
  interestedAllowed: boolean
  ticketsEnabled: boolean
}

export interface RegistrationInfo {
  registration: Registration
  participants: Participant[]
  ticketSettings: TicketSettings | null
  heldPlaces: number
}

export class RegistrationChangeRequest {
  constructor(
    public maxGuestAmount: number,
    public interestedAllowed: boolean,
    public ticketsEnabled: boolean,
    public ticketSettings: TicketSettings | null = null
  ) {}
}

export class ParticipateRequest {
  constructor(
    public size: number,
    public note: string = '',
    public privacyConfirmed: boolean = false,
    public names: string[] = [],
    public seatHoldToken: string | null = null
  ) {}
}

export class ParticipantAddRequest {
  constructor(
    public firstName: string,
    public lastName: string,
    public email: string,
    public phone: string,
    public mobile: string,
    public size: number,
    public note: string = ''
  ) {}
}

export interface ParticipateResponse {
  registration: Registration
  participants: Participant[]
  status: string
}

export interface RegistrationDetails {
  registration: Registration
  participants: ParticipantDetails[]
}

export class ParticipantCancelRequest {
  constructor(
    public message: string,
    public notify = true
  ) {}
}
