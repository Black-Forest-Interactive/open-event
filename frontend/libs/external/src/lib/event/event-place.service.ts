import { Injectable } from '@angular/core'
import { EventPlaceAPI, EventPlaceInfo, SeatHold, SeatHoldRequest, SeatHoldResult } from '@open-event/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class EventPlaceService extends BaseService implements EventPlaceAPI {
  constructor() {
    super('external/event')
    this.retryCount = 0
  }

  getInfo(eventId: string): Observable<EventPlaceInfo> {
    return this.get(`${eventId}/place`)
  }

  hold(eventId: string, request: SeatHoldRequest): Observable<SeatHoldResult> {
    return this.post(`${eventId}/place/hold`, request)
  }

  release(eventId: string, token: string): Observable<SeatHold> {
    return this.delete(`${eventId}/place/hold/${token}`)
  }
}
