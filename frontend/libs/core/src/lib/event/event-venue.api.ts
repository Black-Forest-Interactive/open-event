import { Observable } from 'rxjs'
import { Address } from '../address'
import { Group } from '../group'
import { Room, RoomBookingStatus, Site, Venue, VenueLayout } from '../site'
import { Event, EventChangeRequest } from './event.api'

export interface EventVenueBooking {
  id: number
  groupId: number
  start: string
  finish: string
  status: RoomBookingStatus
  reason: string
}

export interface EventVenueInfo {
  venue: Venue
  room: Room
  site: Site
  address: Address
  layout: VenueLayout | null
  booking: EventVenueBooking | null
  bookingAdopted: boolean
}

export interface EventVenueAvailability {
  available: boolean
}

export interface EventVenueOption {
  venue: Venue
  room: Room
  site: Site
  address: Address
  layouts: VenueLayout[]
  groups: Group[]
}

export class EventVenueChangeRequest {
  constructor(
    public venueId: number,
    public layoutId: number | null,
    public groupId: number | null
  ) {}
}

export interface EventChange {
  request: EventChangeRequest
  venue: EventVenueChangeRequest | null
  assigned: EventVenueInfo | null
}

export interface EventVenueReadAPI {
  getVenueOptions(): Observable<EventVenueOption[]>

  getEventVenue(eventId: number): Observable<EventVenueInfo | null>
}

export interface EventVenueAPI extends EventVenueReadAPI {
  createEvent(request: EventChangeRequest): Observable<Event>

  updateEvent(id: number, request: EventChangeRequest): Observable<Event>

  getAvailability(request: EventVenueChangeRequest, start: string, finish: string, eventId?: number): Observable<EventVenueAvailability>

  assignVenue(eventId: number, request: EventVenueChangeRequest): Observable<EventVenueInfo>

  revokeVenue(eventId: number): Observable<unknown>
}
