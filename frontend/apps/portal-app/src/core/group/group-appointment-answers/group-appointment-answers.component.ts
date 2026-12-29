import { ChangeDetectionStrategy, Component, computed, inject, input, resource } from '@angular/core'
import { DatePipe } from '@angular/common'
import { TranslatePipe } from '@ngx-translate/core'
import { AppointmentAnswer, GroupAppointmentInfo, GroupAppointmentService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, AvatarComponent } from '@open-event/ui'

const ORDER: AppointmentAnswer[] = ['YES', 'MAYBE', 'NO', 'OPEN']

@Component({
  selector: 'portal-group-appointment-answers',
  templateUrl: './group-appointment-answers.component.html',
  imports: [DatePipe, TranslatePipe, LoadingBarComponent, AccountDisplayNamePipe, AvatarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupAppointmentAnswersComponent {
  private service = inject(GroupAppointmentService)

  readonly appointment = input.required<GroupAppointmentInfo>()

  private answerResource = resource({
    params: this.appointment,
    loader: (p) => toPromise(this.service.getAnswers(p.params.groupId, p.params.id), p.abortSignal)
  })

  readonly loading = this.answerResource.isLoading
  readonly failed = computed(() => !!this.answerResource.error())
  readonly groups = computed(() => {
    const answers = this.answerResource.hasValue() ? this.answerResource.value() : []
    return ORDER.map((answer) => ({ answer, entries: answers.filter((a) => a.answer === answer) })).filter((g) => g.entries.length > 0)
  })
}
