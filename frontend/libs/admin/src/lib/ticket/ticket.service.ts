import { Injectable } from '@angular/core'
import { Ticket, TicketRevokeRequest } from '@open-event/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class TicketService extends BaseService {
  constructor() {
    super('backoffice/registration')
    this.retryCount = 0
  }

  getTickets(registrationId: number): Observable<Ticket[]> {
    return this.get(`${registrationId}/ticket`)
  }

  revokeTickets(registrationId: number, request: TicketRevokeRequest): Observable<Ticket[]> {
    return this.post(`${registrationId}/ticket/revoke`, request)
  }
}
