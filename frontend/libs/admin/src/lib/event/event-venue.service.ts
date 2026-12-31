import { HttpParams } from '@angular/common/http'
import { inject, Injectable } from '@angular/core'
import { EventVenueAPI, EventVenueAvailability, EventVenueChangeRequest, EventVenueInfo, EventVenueOption } from '@open-event/core'
import { BaseService } from '@open-event/shared'
import { catchError, Observable, of } from 'rxjs'
import { AccountService } from '../account/account.service'
import { EventService } from './event.service'

@Injectable({
  providedIn: 'root'
})
export class EventVenueService extends BaseService {
  private accountService = inject(AccountService)
  private eventService = inject(EventService)

  constructor() {
    super('backoffice')
    this.retryCount = 0
  }

  getOptions(accountId: number): Observable<EventVenueOption[]> {
    return this.get('venue', new HttpParams().set('accountId', accountId))
  }

  getAvailability(accountId: number, request: EventVenueChangeRequest, start: string, finish: string, eventId?: number): Observable<EventVenueAvailability> {
    let params = new HttpParams().set('accountId', accountId).set('start', start).set('finish', finish).set('setupMinutes', request.setupMinutes).set('teardownMinutes', request.teardownMinutes)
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

  forOwner(accountId: number): EventVenueAPI {
    return {
      getVenueOptions: () => this.getOptions(accountId).pipe(catchError(() => of([]))),
      getEventVenue: (eventId) => this.getByEvent(eventId).pipe(catchError(() => of(null))),
      createEvent: (request) => this.accountService.createEvent(accountId, request),
      updateEvent: (id, request) => this.eventService.updateEvent(id, request),
      getAvailability: (request, start, finish, eventId) => this.getAvailability(accountId, request, start, finish, eventId),
      assignVenue: (eventId, request) => this.assign(eventId, request),
      revokeVenue: (eventId) => this.revoke(eventId)
    }
  }
}
