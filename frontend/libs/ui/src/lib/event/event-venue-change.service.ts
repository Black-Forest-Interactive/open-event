import { inject, Injectable } from '@angular/core'
import { HttpErrorResponse } from '@angular/common/http'
import { TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Event, EventChange, EventChangeRequest, EventVenueAPI, EventVenueChangeRequest, EventVenueInfo } from '@open-event/core'
import { catchError, map, Observable, of, switchMap, throwError } from 'rxjs'
import { DateTime } from 'luxon'

export class RoomOccupiedError extends Error {}

@Injectable({
  providedIn: 'root'
})
export class EventVenueChangeService {
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)

  create(api: EventVenueAPI, change: Omit<EventChange, 'assigned'>): Observable<Event> {
    return this.checkRoom(api, change.request, change.venue).pipe(
      switchMap(() => api.createEvent(change.request)),
      switchMap((event) => this.assign(api, event, { ...change, assigned: null }))
    )
  }

  update(api: EventVenueAPI, id: number, change: EventChange): Observable<Event> {
    return this.checkRoom(api, change.request, change.venue, id).pipe(
      switchMap(() => (this.isRevokeRequired(change) ? this.revoke(api, id) : of(null))),
      switchMap(() => api.updateEvent(id, change.request)),
      switchMap((event) => this.assign(api, event, change))
    )
  }

  rebook(api: EventVenueAPI, event: Event, { venue, layout, booking, seatSelection, setupMinutes, teardownMinutes }: EventVenueInfo): Observable<EventVenueInfo> {
    const request = new EventVenueChangeRequest(venue.id, layout?.id ?? null, booking?.groupId ?? null, seatSelection, setupMinutes, teardownMinutes)
    return this.checkRoom(api, event, request, event.id).pipe(switchMap(() => api.assignVenue(event.id, request)))
  }

  getErrorKey(error: unknown, fallback: string): string {
    return error instanceof RoomOccupiedError ? 'event.message.roomOccupied' : fallback
  }

  private checkRoom(api: EventVenueAPI, { start, finish }: Pick<EventChangeRequest, 'start' | 'finish'>, venue: EventVenueChangeRequest | null, eventId?: number): Observable<unknown> {
    if (!venue) return of(null)
    return api.getAvailability(venue, start, finish, eventId).pipe(
      catchError(() => of({ available: true })),
      map(({ available }) => {
        if (!available) throw new RoomOccupiedError()
      })
    )
  }

  private isRevokeRequired({ request, venue, assigned }: EventChange): boolean {
    if (!assigned) return false
    if (!venue) return true
    return assigned.venue.id !== venue.venueId && !this.isSameTime(request, assigned)
  }

  private isSameTime(request: EventChangeRequest, { booking, bookingAdopted, setupMinutes, teardownMinutes }: EventVenueInfo): boolean {
    if (!booking) return true
    const start = +DateTime.fromISO(request.start).minus({ minutes: setupMinutes })
    const finish = +DateTime.fromISO(request.finish).plus({ minutes: teardownMinutes })
    const [bookedStart, bookedFinish] = [booking.start, booking.finish].map((time) => +DateTime.fromISO(time))
    return bookingAdopted ? bookedStart <= start && bookedFinish >= finish : bookedStart === start && bookedFinish === finish
  }

  private isUnchanged(venue: EventVenueChangeRequest, assigned: EventVenueInfo | null): boolean {
    if (assigned?.venue.id !== venue.venueId || (assigned.layout?.id ?? null) !== venue.layoutId || assigned.seatSelection !== venue.seatSelection) return false
    if (assigned.setupMinutes !== venue.setupMinutes || assigned.teardownMinutes !== venue.teardownMinutes) return false
    return !assigned.booking || venue.groupId === null || assigned.booking.groupId === venue.groupId
  }

  private assign(api: EventVenueAPI, event: Event, { venue, assigned }: EventChange): Observable<Event> {
    if (!venue) return of(event)
    if (this.isUnchanged(venue, assigned)) return of(event)
    return api.assignVenue(event.id, venue).pipe(
      map(() => event),
      catchError(() => {
        this.translate.get('event.message.venueFailed').subscribe((msg) => this.toast.error(msg))
        return of(event)
      })
    )
  }

  private revoke(api: EventVenueAPI, id: number): Observable<unknown> {
    return api.revokeVenue(id).pipe(catchError((error: HttpErrorResponse) => (error.status === 404 ? of(null) : throwError(() => error))))
  }
}
