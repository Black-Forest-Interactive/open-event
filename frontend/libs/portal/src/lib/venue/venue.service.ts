import { HttpParams } from '@angular/common/http'
import { Injectable } from '@angular/core'
import { EventVenueAvailability, EventVenueChangeRequest, EventVenueInfo, EventVenueOption } from '@open-event/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class VenueService extends BaseService {
  constructor() {
    super('portal')
    this.retryCount = 1
  }

  getOptions(): Observable<EventVenueOption[]> {
    return this.get('venue')
  }

  getAvailability(request: EventVenueChangeRequest, start: string, finish: string, eventId?: number): Observable<EventVenueAvailability> {
    let params = new HttpParams().set('start', start).set('finish', finish).set('setupMinutes', request.setupMinutes).set('teardownMinutes', request.teardownMinutes)
    if (request.groupId !== null) params = params.set('groupId', request.groupId)
    if (eventId !== undefined) params = params.set('eventId', eventId)
    return this.get(`venue/${request.venueId}/availability`, params)
  }

  getByEvent(eventId: number): Observable<EventVenueInfo> {
    return this.get(`event/${eventId}/venue`)
  }

  assign(eventId: number, request: EventVenueChangeRequest): Observable<EventVenueInfo> {
    return this.put(`event/${eventId}/venue`, request)
  }

  revoke(eventId: number): Observable<unknown> {
    return this.delete(`event/${eventId}/venue`)
  }
}
