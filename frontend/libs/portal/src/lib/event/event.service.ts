import { Injectable } from '@angular/core'
import { HttpParams, HttpResponse } from '@angular/common/http'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Event, EventCancelRequest, EventChangeRequest, EventContact, EventInfo, EventSearchRequest, EventSearchResponse, EventUpdateTextRequest } from '@open-event/core'
import { Observable } from 'rxjs'

export type EventPosterFormat = 'A4' | 'A5' | 'SQUARE'

@Injectable({
  providedIn: 'root'
})
export class EventService extends BaseService {
  constructor() {
    super('portal/event')
    this.retryCount = 1
  }

  search(request: EventSearchRequest, page: number, size: number): Observable<EventSearchResponse> {
    const params = new HttpParams().set('page', page).set('size', size)
    return this.post('search', request, params)
  }

  getEvent(id: number): Observable<Event> {
    return this.get('' + id)
  }

  getEventInfo(id: number): Observable<EventInfo> {
    return this.get('' + id + '/info')
  }

  /** contact of the organizer, only available for the organizer and registered participants */
  getEventContact(id: number): Observable<EventContact> {
    return this.get(`${id}/contact`)
  }

  create(request: EventChangeRequest): Observable<Event> {
    return this.post('', request)
  }

  update(id: number, request: EventChangeRequest): Observable<Event> {
    return this.put(id + '', request)
  }

  deleteEvent(id: number): Observable<Event> {
    return this.delete('' + id)
  }

  cancel(id: number, reason: string): Observable<Event> {
    return this.post('' + id + '/cancel', new EventCancelRequest(reason))
  }

  publish(id: number): Observable<Event> {
    return this.put('' + id + '/published', new PatchRequest(true))
  }

  setShared(id: number, enabled: boolean): Observable<EventInfo> {
    return this.put('' + id + '/shared', new PatchRequest(enabled))
  }

  setBookmarked(id: number): Observable<EventInfo> {
    return this.put('' + id + '/bookmark', {})
  }

  clearBookmarked(id: number): Observable<EventInfo> {
    return this.delete('' + id + '/bookmark')
  }

  setTitle(id: number, value: string): Observable<Event> {
    return this.put('' + id + '/title', new PatchRequest(value))
  }

  setShortText(id: number, value: string): Observable<Event> {
    return this.put('' + id + '/shortText', new PatchRequest(value))
  }

  setLongText(id: number, value: string): Observable<Event> {
    return this.put('' + id + '/longText', new PatchRequest(value))
  }

  setTags(id: number, value: string[]): Observable<Event> {
    return this.put('' + id + '/tags', new PatchRequest(value))
  }

  setText(id: number, request: EventUpdateTextRequest): Observable<Event> {
    return this.put('' + id + '/text', request)
  }

  setCategories(id: number, value: number[]): Observable<Event> {
    return this.put('' + id + '/categories', new PatchRequest(value))
  }

  setAudiences(id: number, value: number[]): Observable<Event> {
    return this.put('' + id + '/audiences', new PatchRequest(value))
  }

  exportEvent(eventId: number, format: EventPosterFormat = 'A4'): Observable<HttpResponse<Blob>> {
    return this.getBlob(`${eventId}/pdf?format=${format}`)
  }
}
