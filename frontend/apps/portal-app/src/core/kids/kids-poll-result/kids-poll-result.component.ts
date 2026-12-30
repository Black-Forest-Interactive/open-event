import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { RouterLink } from '@angular/router'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { AppointmentAnswer, KidsPollServiceInfo } from '@open-event/portal'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { countAnswers, isMissing, POLL_ANSWERS, POLL_ICONS, toRows } from '../kids-poll.util'

const STYLES: Record<AppointmentAnswer, string> = {
  OPEN: 'text-on-surface-variant',
  YES: 'bg-tertiary-container text-on-tertiary-container',
  MAYBE: 'bg-notice text-on-notice',
  NO: 'bg-surface-container-highest text-on-surface-variant'
}

@Component({
  selector: 'portal-kids-poll-result',
  templateUrl: './kids-poll-result.component.html',
  imports: [RouterLink, DatePipe, MatIcon, TranslatePipe, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsPollResultComponent {
  readonly groupId = input.required<number>()
  readonly services = input.required<KidsPollServiceInfo[]>()

  readonly icons = POLL_ICONS
  readonly styles = STYLES
  readonly legend: AppointmentAnswer[] = [...POLL_ANSWERS, 'OPEN']
  readonly rows = computed(() => toRows(this.services()))
  readonly columns = computed(() => this.services().map((service) => ({ service, yes: countAnswers(service, 'YES'), missing: isMissing(service) })))
}
