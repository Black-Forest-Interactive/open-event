import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { AppointmentAnswer, KidsPollServiceInfo } from '@open-event/portal'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { getProgress } from '../../group/group-appointment.util'
import { countAnswers, isMissing, POLL_ANSWERS, POLL_ICONS } from '../kids-poll.util'

@Component({
  selector: 'portal-kids-poll-service',
  templateUrl: './kids-poll-service.component.html',
  imports: [DatePipe, MatIcon, TranslatePipe],
  providers: [AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsPollServiceComponent {
  private displayName = inject(AccountDisplayNamePipe)

  readonly service = input.required<KidsPollServiceInfo>()
  readonly saving = input(false)
  readonly answered = output<AppointmentAnswer>()

  readonly answers = POLL_ANSWERS
  readonly icons = POLL_ICONS
  readonly yes = computed(() => countAnswers(this.service(), 'YES'))
  readonly missing = computed(() => isMissing(this.service()))
  readonly progress = computed(() => getProgress(this.yes(), this.service().needed ?? 1))
  readonly yesNames = computed(() => this.getNames('YES'))
  readonly maybeNames = computed(() => this.getNames('MAYBE'))

  private getNames(answer: AppointmentAnswer): string {
    return this.service()
      .answers.filter((a) => a.answer === answer)
      .map((a) => this.displayName.transform(a.account))
      .join(', ')
  }
}
