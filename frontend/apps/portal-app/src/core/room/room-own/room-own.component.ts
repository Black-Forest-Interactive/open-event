import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { Location } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { RoomBookingInfo, RoomService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { RoomBookingRowComponent } from '../room-booking-row/room-booking-row.component'

const VISIBLE_DATES = 3

interface OwnEntry {
  id: number
  bookings: RoomBookingInfo[]
}

@Component({
  selector: 'portal-room-own',
  templateUrl: './room-own.component.html',
  imports: [RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, RoomBookingRowComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomOwnComponent {
  private service = inject(RoomService)
  private location = inject(Location)

  private bookingResource = resource({
    loader: (p) => toPromise(this.service.getOwnBookings(), p.abortSignal)
  })
  private bookings = linkedSignal<RoomBookingInfo[] | undefined, RoomBookingInfo[]>({
    source: () => (this.bookingResource.hasValue() ? this.bookingResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value ?? []
  })
  private expanded = signal<number[]>([])

  readonly reloading = this.bookingResource.isLoading
  readonly failed = computed(() => !!this.bookingResource.error())
  readonly entries = computed<OwnEntry[]>(() => {
    const series = new Map<number, OwnEntry>()
    const entries: OwnEntry[] = []
    this.bookings().forEach((booking) => {
      const existing = booking.seriesId ? series.get(booking.seriesId) : undefined
      if (existing) {
        existing.bookings.push(booking)
        return
      }
      const entry = { id: booking.id, bookings: [booking] }
      entries.push(entry)
      if (booking.seriesId) series.set(booking.seriesId, entry)
    })
    return entries
  })

  goBack() {
    this.location.back()
  }

  reload() {
    this.bookingResource.reload()
  }

  getVisible(entry: OwnEntry): RoomBookingInfo[] {
    return this.isExpanded(entry) ? entry.bookings : entry.bookings.slice(0, VISIBLE_DATES)
  }

  getHiddenCount(entry: OwnEntry): number {
    return Math.max(entry.bookings.length - VISIBLE_DATES, 0)
  }

  isExpanded(entry: OwnEntry): boolean {
    return this.expanded().includes(this.getKey(entry))
  }

  toggle(entry: OwnEntry) {
    const key = this.getKey(entry)
    this.expanded.update((keys) => (keys.includes(key) ? keys.filter((k) => k !== key) : [...keys, key]))
  }

  private getKey(entry: OwnEntry): number {
    return entry.bookings[0].seriesId ?? 0
  }
}
