import { inject, Injectable } from '@angular/core'
import { EventPlaceAPI, EventPlaceInfo, SeatHold, SeatHoldRequest, SeatHoldResult } from '@open-event/core'
import { EventPlaceService } from '@open-event/portal'
import { Observable, of } from 'rxjs'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'

@Injectable({
  providedIn: 'root'
})
export class PortalEventPlaceAPI implements EventPlaceAPI {
  private service = inject(EventPlaceService)
  private dashboardService = inject(DashboardService)

  getInfo(eventId: string): Observable<EventPlaceInfo | null> {
    return ['group', 'site'].every((module) => this.dashboardService.isModuleActive(module)) ? this.service.getInfo(eventId) : of(null)
  }

  hold(eventId: string, request: SeatHoldRequest): Observable<SeatHoldResult> {
    return this.service.hold(eventId, request)
  }

  release(eventId: string, token: string): Observable<SeatHold> {
    return this.service.release(eventId, token)
  }
}
