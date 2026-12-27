import { ChangeDetectionStrategy, Component, computed, inject, input, output, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { DateTime } from 'luxon'
import { RoomService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { RoomBookingRowComponent } from '../room-booking-row/room-booking-row.component'

@Component({
  selector: 'portal-room-occupancy',
  templateUrl: './room-occupancy.component.html',
  imports: [DatePipe, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, RoomBookingRowComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomOccupancyComponent {
  private service = inject(RoomService)

  roomId = input.required<number>()
  changed = output<void>()

  private week = signal(toWeek(DateTime.now()))
  private bookingResource = resource({
    params: () => ({ roomId: this.roomId(), from: this.from(), to: this.to() }),
    loader: (p) => toPromise(this.service.getBookings(p.params.roomId, p.params.from, p.params.to), p.abortSignal)
  })

  readonly from = computed(() => this.week())
  readonly to = computed(() => DateTime.fromISO(this.week()).plus({ days: 6 }).toISODate() ?? '')
  readonly currentWeek = computed(() => this.week() === toWeek(DateTime.now()))
  readonly loading = this.bookingResource.isLoading
  readonly failed = computed(() => !!this.bookingResource.error())
  readonly bookings = computed(() => (this.bookingResource.hasValue() ? this.bookingResource.value() : []))

  move(weeks: number) {
    this.setWeek(DateTime.fromISO(this.week()).plus({ weeks }))
  }

  today() {
    this.setWeek(DateTime.now())
  }

  show(date: string) {
    this.setWeek(DateTime.fromISO(date))
    this.reload()
  }

  reload() {
    this.bookingResource.reload()
  }

  handleChanged() {
    this.reload()
    this.changed.emit()
  }

  private setWeek(date: DateTime) {
    this.week.set(toWeek(date))
  }
}

function toWeek(date: DateTime): string {
  return date.startOf('week').toISODate() ?? ''
}
