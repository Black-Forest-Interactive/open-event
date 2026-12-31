import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { PublicTicketBooking, PublicTicketCancelRequest } from './ticket.api'

@Injectable({
  providedIn: 'root'
})
export class TicketService extends BaseService {
  constructor() {
    super('external/ticket')
    this.retryCount = 0
  }

  getBooking(token: string): Observable<PublicTicketBooking> {
    return this.get(token)
  }

  changeSize(token: string, size: number): Observable<PublicTicketBooking> {
    return this.put(token + '/size', new PatchRequest(size))
  }

  cancel(token: string, request: PublicTicketCancelRequest): Observable<PublicTicketBooking> {
    return this.post(token + '/cancel', request)
  }
}
