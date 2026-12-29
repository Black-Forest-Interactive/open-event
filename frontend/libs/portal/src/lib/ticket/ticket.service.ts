import { HttpResponse } from '@angular/common/http'
import { Injectable } from '@angular/core'
import { Ticket, TicketAdmission, TicketCheckInRequest, TicketCheckInResult, TicketNameChangeRequest, TicketRevokeRequest } from '@open-event/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class TicketService extends BaseService {
  constructor() {
    super('portal/registration')
    this.retryCount = 1
  }

  getTickets(registrationId: number): Observable<Ticket[]> {
    return this.get(`${registrationId}/ticket`)
  }

  getAdmission(registrationId: number): Observable<TicketAdmission> {
    return this.get(`${registrationId}/ticket/check-in`)
  }

  checkIn(registrationId: number, request: TicketCheckInRequest): Observable<TicketCheckInResult> {
    return this.post(`${registrationId}/ticket/check-in`, request)
  }

  revertCheckIn(registrationId: number, id: number): Observable<Ticket> {
    return this.delete(`${registrationId}/ticket/${id}/check-in`)
  }

  revokeTickets(registrationId: number, request: TicketRevokeRequest): Observable<Ticket[]> {
    return this.post(`${registrationId}/ticket/revoke`, request)
  }

  getOwn(registrationId: number): Observable<Ticket[]> {
    return this.get(`${registrationId}/ticket/own`)
  }

  setName(registrationId: number, id: number, request: TicketNameChangeRequest): Observable<Ticket> {
    return this.put(`${registrationId}/ticket/${id}/name`, request)
  }

  getOwnPdf(registrationId: number): Observable<HttpResponse<Blob>> {
    return this.getBlob(`${registrationId}/ticket/own/pdf`)
  }

  returnTickets(registrationId: number, request: TicketRevokeRequest): Observable<Ticket[]> {
    return this.post(`${registrationId}/ticket/return`, request)
  }
}
