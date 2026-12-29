import { Injectable } from '@angular/core'
import { SeatReservation, SeatReservationChangeRequest, SeatReservationPlaceRequest, SeatReservationPlaceResult, TicketContact } from '@open-event/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class SeatReservationService extends BaseService {
  constructor() {
    super('portal/event')
    this.retryCount = 0
  }

  getReservations(eventId: number): Observable<SeatReservation[]> {
    return this.get(`${eventId}/reservation`)
  }

  createReservation(eventId: number, request: SeatReservationChangeRequest): Observable<SeatReservation> {
    return this.post(`${eventId}/reservation`, request)
  }

  updateReservation(eventId: number, id: number, request: SeatReservationChangeRequest): Observable<SeatReservation> {
    return this.put(`${eventId}/reservation/${id}`, request)
  }

  setPlaces(eventId: number, id: number, request: SeatReservationPlaceRequest): Observable<SeatReservationPlaceResult> {
    return this.put(`${eventId}/reservation/${id}/place`, request)
  }

  fill(eventId: number, id: number): Observable<SeatReservation> {
    return this.post(`${eventId}/reservation/${id}/fill`, {})
  }

  issueTickets(eventId: number, id: number, contact: TicketContact): Observable<SeatReservation> {
    return this.post(`${eventId}/reservation/${id}/ticket`, contact)
  }

  deleteReservation(eventId: number, id: number): Observable<SeatReservation> {
    return this.delete(`${eventId}/reservation/${id}`)
  }
}
