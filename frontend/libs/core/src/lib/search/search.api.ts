import { Page } from '@open-event/shared'
import { AccountInfo } from '../account'
import { Audience } from '../audience'
import { Category } from '../category'

export class EventSearchRequest {
  public constructor(
    public fullTextSearch: string,
    public from: string | undefined,
    public to: string | undefined,
    public ownEvents: boolean,
    public participatingEvents: boolean,
    public onlyAvailableEvents: boolean,
    public categories: string[] = [],
    public bookmarked: boolean = false,
    public featured: boolean = false,
    public audiences: string[] = [],
    public status: string[] = [],
    public excludedCategories: string[] = [],
    public excludedAudiences: string[] = []
  ) {}
}

export function defaultEventSearchRequest() {
  return new EventSearchRequest('', undefined, undefined, false, false, false, [])
}

export interface EventSearchResponse {
  result: Page<EventSearchEntry>
}

export interface EventSearchEntry {
  // event data
  id: number
  created: string
  updated: string
  start: string
  finish: string

  title: string
  shortText: string
  longText: string
  status: string
  published: boolean
  shared: boolean

  owner: AccountInfo

  // location data
  hasLocation: boolean
  street: string
  streetNumber: string
  zip: string
  city: string
  country: string

  lat: number
  lon: number

  // registration data
  hasSpaceLeft: boolean
  maxGuestAmount: number
  amountAccepted: number
  amountOnWaitingList: number
  remainingSpace: number

  // user specific flags
  ownEvent: boolean
  participatingEvent: boolean
  ownTickets: number
  ownParticipation?: OwnParticipation | null
  bookmarked: boolean
  featured: boolean

  // categories
  categories: string[]
  audiences: string[]
  tags: string[]
}

export type OwnParticipationStatus = 'CONFIRMED' | 'REQUESTED' | 'WAITING_LIST'

export interface OwnParticipation {
  registrationId: number
  status: OwnParticipationStatus
}

export class AccountSearchRequest {
  public constructor(public fullTextSearch: string) {}
}

export interface AccountSearchResponse {
  result: Page<AccountSearchEntry>
}

export interface AccountSearchEntry {
  id: number
  name: string
  email: string
  phone: string
  mobile: string
  firstName: string
  lastName: string
}

export class CategorySearchRequest {
  public constructor(public fullTextSearch: string) {}
}

export interface CategorySearchResponse {
  result: Page<Category>
}

export class AudienceSearchRequest {
  public constructor(public fullTextSearch: string) {}
}

export interface AudienceSearchResponse {
  result: Page<Audience>
}

export interface SearchOperatorInfo {
  key: string
  name: string
  status: string
  statistics: SearchOperatorStats
}

export interface SearchOperatorStats {
  total: number
  successful: number
  failed: number
}
