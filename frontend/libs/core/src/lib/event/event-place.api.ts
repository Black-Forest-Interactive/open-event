import { Observable } from 'rxjs'
import { VenueLayoutPlan } from '../site'
import { SeatSelection } from './event-venue.api'

export type SeatState = 'TAKEN' | 'RESERVED'

export interface OccupiedSeat {
  seatId: number
  state: SeatState
}

export interface StandingAvailability {
  blockId: number
  capacity: number
  free: number
}

export interface EventPlaceInfo {
  seatSelection: SeatSelection
  plan: VenueLayoutPlan
  occupied: OccupiedSeat[]
  standing: StandingAvailability[]
}

export interface StandingHoldRequest {
  blockId: number
  amount: number
}

export interface SeatHoldRequest {
  token: string | null
  seatIds: number[]
  standing: StandingHoldRequest[]
}

export interface HeldPlace {
  blockId: number
  seatId: number | null
}

export interface SeatHold {
  token: string
  expires: string
  secondsLeft: number
  places: HeldPlace[]
}

export interface SeatHoldResult {
  hold: SeatHold | null
  unavailableSeatIds: number[]
  unavailableBlockIds: number[]
}

export interface EventPlaceAPI {
  getInfo(eventId: string): Observable<EventPlaceInfo | null>
  hold(eventId: string, request: SeatHoldRequest): Observable<SeatHoldResult>
  release(eventId: string, token: string): Observable<unknown>
}
