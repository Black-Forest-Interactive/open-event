export type TicketStatus = 'VALID' | 'CANCELED' | 'REVOKED'

export type TicketPlaceType = 'SEAT' | 'WHEELCHAIR' | 'STANDING' | 'FREE'

export interface TicketPlace {
  type: TicketPlaceType
  blockId: number | null
  label: string
}

export interface Ticket {
  id: number
  registrationId: number
  participantId: number | null
  code: string
  token: string
  name: string
  status: TicketStatus
  checkedIn: string | null
  entrance: string
  timestamp: string
  place: TicketPlace | null
}

export interface TicketSettings {
  waitingList: boolean
  cancelMinutes: number | null
  admissionMinutes: number | null
  maxPerRegistration: number | null
}

export class TicketNameChangeRequest {
  constructor(public name: string) {}
}

export type TicketCheckInStatus = 'CHECKED_IN' | 'ALREADY_CHECKED_IN' | 'NOT_VALID' | 'UNKNOWN'

export interface TicketAdmission {
  valid: number
  checkedIn: number
}

export interface TicketCheckInResult {
  status: TicketCheckInStatus
  ticket: Ticket | null
  bookedBy: string
  position: number
  amount: number
  admission: TicketAdmission
}

export class TicketCheckInRequest {
  constructor(
    public code: string,
    public entrance: string
  ) {}
}

export class TicketRevokeRequest {
  constructor(public ticketIds: number[]) {}
}
