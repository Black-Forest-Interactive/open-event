import { HeldPlace, StandingHoldRequest } from './event-place.api'

export interface SeatReservation {
  id: number
  name: string
  amount: number
  places: HeldPlace[]
}

export class SeatReservationChangeRequest {
  constructor(
    public name: string,
    public amount: number
  ) {}
}

export interface SeatReservationPlaceRequest {
  seatIds: number[]
  standing: StandingHoldRequest[]
}

export interface SeatReservationPlaceResult {
  reservation: SeatReservation
  unavailableSeatIds: number[]
  unavailableBlockIds: number[]
}

export class TicketContact {
  constructor(
    public firstName: string,
    public lastName: string,
    public email: string
  ) {}
}
