import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core'
import { EventInfo } from '@open-event/core'
import { TranslatePipe } from '@ngx-translate/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'

@Component({
  selector: 'portal-event-bookbar',
  templateUrl: './event-bookbar.component.html',
  styleUrl: './event-bookbar.component.scss',
  imports: [TranslatePipe, MatButton, MatIcon],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventBookbarComponent {
  info = input.required<EventInfo>()
  reloading = input(false)

  participate = output<void>()

  private registration = computed(() => this.info().registration)
  private taken = computed(() => this.registration()?.participants.filter((p) => !p.waitingList).reduce((sum, p) => sum + p.size, 0) ?? 0)
  readonly remaining = computed(() => Math.max(0, (this.registration()?.registration.maxGuestAmount ?? 0) - this.taken()))
}
