import { Component, computed, inject, input, resource, ChangeDetectionStrategy } from '@angular/core'
import { EventInfo } from '@open-event/core'
import { EventVenueService } from '@open-event/admin'
import { toPromise } from '@open-event/shared'
import { LocationMapComponent, RoomBookingStatusComponent } from '@open-event/ui'
import { TranslatePipe } from '@ngx-translate/core'
import { MatCard } from '@angular/material/card'

@Component({
  selector: 'admin-event-details-location',
  imports: [TranslatePipe, LocationMapComponent, MatCard, RoomBookingStatusComponent],
  templateUrl: './event-details-location.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-details-location.component.scss'
})
export class EventDetailsLocationComponent {
  private service = inject(EventVenueService)

  event = input.required<EventInfo>()
  private venueResource = resource({
    params: () => this.event(),
    loader: (p) => toPromise(this.service.getByEvent(p.params.event.id), p.abortSignal)
  })
  readonly venue = computed(() => (this.venueResource.hasValue() ? this.venueResource.value() : undefined))
}
