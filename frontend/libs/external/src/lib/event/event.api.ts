import { PublicAccount } from '../account/account.api'

export interface PublicEvent {
  key: string

  start: string
  finish: string

  title: string
  shortText: string
  longText: string

  owner: PublicAccount

  // location data
  hasLocation: boolean
  zip: string
  city: string
  country: string

  // registration data
  hasSpaceLeft: boolean
  maxGuestAmount: number
  amountAccepted: number
  amountOnWaitingList: number
  remainingSpace: number
  maxPerRegistration: number | null
  ticketsEnabled: boolean
  waitingListAllowed: boolean
  admissionMinutes: number | null

  // categories
  categories: string[]
  tags: string[]
}

export interface PublicEventVenue {
  name: string
  site: string
  room: string
  roomLabel: string
}

export interface EventParticipationSettings {
  requireValidateCode: boolean
}

export class PublicEventSearchRequest {
  public constructor(
    public fullTextSearch: string,
    public from: string | undefined,
    public to: string | undefined,
    public onlyAvailableEvents: boolean,
    public featured: boolean
  ) {}
}
