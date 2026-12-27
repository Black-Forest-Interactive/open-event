import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { TranslatePipe } from '@ngx-translate/core'
import { RoomBookingStatus } from '@open-event/core'

const STYLES: Record<RoomBookingStatus, string> = {
  REQUESTED: 'bg-notice text-on-notice',
  CONFIRMED: 'bg-tertiary-container text-on-tertiary-container',
  REJECTED: 'bg-error-container text-on-error-container',
  EXPIRED: 'bg-surface-container-highest text-on-surface-variant',
  CANCELED: 'bg-surface-container-highest text-on-surface-variant'
}

@Component({
  selector: 'lib-room-booking-status',
  template: `<span [class]="style()" class="inline-block px-2 py-[3px] rounded-full text-xs font-medium">{{ 'room.status.' + status() | translate }}</span>`,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class RoomBookingStatusComponent {
  status = input.required<RoomBookingStatus>()
  readonly style = computed(() => STYLES[this.status()])
}
