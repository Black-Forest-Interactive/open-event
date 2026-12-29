import { inject, Injectable } from '@angular/core'
import { Event, EventChange, EventChangeRequest, EventVenueAPI, EventVenueAvailability, EventVenueChangeRequest, EventVenueInfo, EventVenueOption } from '@open-event/core'
import { EventService, VenueService } from '@open-event/portal'
import { EventVenueChangeService } from '@open-event/ui'
import { catchError, map, Observable, of, switchMap } from 'rxjs'
import { DashboardService } from '../../shared/dashboard/dashboard.service'

@Injectable({
  providedIn: 'root'
})
export class EventVenueService implements EventVenueAPI {
  private eventService = inject(EventService)
  private venueService = inject(VenueService)
  private changeService = inject(EventVenueChangeService)
  private dashboardService = inject(DashboardService)

  getVenueOptions(): Observable<EventVenueOption[]> {
    if (!this.isActive()) return of([])
    return this.venueService.getOptions().pipe(catchError(() => of([])))
  }

  getEventVenue(eventId: number): Observable<EventVenueInfo | null> {
    if (!this.isActive()) return of(null)
    return this.venueService.getByEvent(eventId).pipe(catchError(() => of(null)))
  }

  getSelectableEventVenue(eventId: number): Observable<EventVenueInfo | null> {
    return this.getEventVenue(eventId).pipe(
      switchMap((info) => (info ? this.getVenueOptions().pipe(map((options) => (options.some((o) => o.venue.id === info.venue.id) ? { ...info, placesBooked: false } : null))) : of(null)))
    )
  }

  createEvent(request: EventChangeRequest): Observable<Event> {
    return this.eventService.create(request)
  }

  updateEvent(id: number, request: EventChangeRequest): Observable<Event> {
    return this.eventService.update(id, request)
  }

  getAvailability(request: EventVenueChangeRequest, start: string, finish: string, eventId?: number): Observable<EventVenueAvailability> {
    return this.venueService.getAvailability(request, start, finish, eventId)
  }

  assignVenue(eventId: number, request: EventVenueChangeRequest): Observable<EventVenueInfo> {
    return this.venueService.assign(eventId, request)
  }

  revokeVenue(eventId: number): Observable<unknown> {
    return this.venueService.revoke(eventId)
  }

  create(change: Omit<EventChange, 'assigned'>): Observable<Event> {
    return this.changeService.create(this, change)
  }

  update(id: number, change: EventChange): Observable<Event> {
    return this.changeService.update(this, id, change)
  }

  rebook(event: Event, info: EventVenueInfo): Observable<EventVenueInfo> {
    return this.changeService.rebook(this, event, info)
  }

  getErrorKey(error: unknown, fallback: string): string {
    return this.changeService.getErrorKey(error, fallback)
  }

  private isActive(): boolean {
    return ['group', 'site'].every((module) => this.dashboardService.isModuleActive(module))
  }
}
