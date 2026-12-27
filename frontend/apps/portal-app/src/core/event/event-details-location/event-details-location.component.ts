import { Component, computed, inject, input, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { EventInfo, EventVenueBooking, EventVenueInfo, RoomBookingStatus } from '@open-event/core'
import { LocationMapComponent, RoomBookingStatusComponent, RoomOccupiedError } from '@open-event/ui'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { DateTime } from 'luxon'
import { toPromise } from '@open-event/shared'
import { EventVenueService } from '../event-venue.service'

const ENDED: RoomBookingStatus[] = ['REJECTED', 'EXPIRED', 'CANCELED']

@Component({
  selector: 'portal-event-details-location',
  templateUrl: './event-details-location.component.html',
  styleUrl: './event-details-location.component.scss',
  imports: [LocationMapComponent, MatButton, MatIcon, RoomBookingStatusComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventDetailsLocationComponent {
  private service = inject(EventVenueService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)

  info = input.required<EventInfo>()
  private venueResource = resource({
    params: () => this.info().event.id,
    loader: (p) => toPromise(this.service.getEventVenue(p.params), p.abortSignal)
  })
  readonly venue = computed(() => this.venueResource.value())
  readonly processing = signal(false)

  isEnded(booking: EventVenueBooking): boolean {
    return ENDED.includes(booking.status)
  }

  canRebook(booking: EventVenueBooking): boolean {
    const { status, start } = this.info().event
    return this.isEnded(booking) && status !== 'CANCELED' && DateTime.fromISO(start) > DateTime.now()
  }

  rebook(venue: EventVenueInfo) {
    if (this.processing()) return
    this.processing.set(true)
    this.service.rebook(this.info().event, venue).subscribe({
      next: (result) => {
        this.venueResource.set(result)
        this.translate.get(result.booking?.status === 'REQUESTED' ? 'room.message.bookingRequested' : 'room.message.bookingBooked').subscribe((msg) => this.toast.success(msg))
        this.processing.set(false)
      },
      error: (error) => {
        this.translate.get(error instanceof RoomOccupiedError ? 'room.preview.occupied' : 'room.message.bookingFailed').subscribe((msg) => this.toast.error(msg))
        this.processing.set(false)
      }
    })
  }
}
