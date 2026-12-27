import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Observable } from 'rxjs'
import { RoomBookingInfo, RoomService } from '@open-event/portal'
import { EventDateTileComponent, RoomBookingStatusComponent } from '@open-event/ui'

@Component({
  selector: 'portal-room-booking-row',
  templateUrl: './room-booking-row.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, EventDateTileComponent, RoomBookingStatusComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomBookingRowComponent {
  private service = inject(RoomService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  booking = input.required<RoomBookingInfo>()
  own = input(false)
  changed = output<void>()

  readonly asking = signal(false)
  readonly processing = signal(false)

  toggle() {
    this.asking.update((value) => !value)
  }

  cancelBooking() {
    this.run(this.service.cancelBooking(this.booking().id), 'room.message.canceled')
  }

  cancelSeries(seriesId: number) {
    this.run(this.service.cancelSeries(seriesId), 'room.message.seriesCanceled')
  }

  private run(action: Observable<unknown>, messageKey: string) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: () => {
        this.translate.get(messageKey).subscribe((msg) => this.toast.success(msg))
        this.finish()
      },
      error: () => {
        this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
        this.finish()
      }
    })
  }

  private finish() {
    this.processing.set(false)
    this.asking.set(false)
    this.changed.emit()
  }
}
