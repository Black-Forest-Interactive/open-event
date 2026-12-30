import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Observable } from 'rxjs'
import { APPOINTMENT_REMINDERS, AppointmentAnswer, AppointmentReminder, GroupAppointmentInfo, GroupAppointmentService } from '@open-event/portal'
import { AccountDisplayNamePipe, EventDateTileComponent, RoomBookingStatusComponent } from '@open-event/ui'
import { GroupAppointmentAnswersComponent } from '../group-appointment-answers/group-appointment-answers.component'
import { getProgress } from '../group-appointment.util'
import { GroupLineupComponent } from '../group-lineup/group-lineup.component'
import { GroupScope } from '../group-scope.util'

const ANSWER_ICONS: Record<AppointmentAnswer, string> = { OPEN: 'schedule', YES: 'check', MAYBE: 'help', NO: 'close' }

const ANSWER_STYLES: Record<AppointmentAnswer, string> = {
  OPEN: 'bg-notice text-on-notice',
  YES: 'bg-tertiary-container text-on-tertiary-container',
  MAYBE: 'bg-surface-container-highest text-on-surface',
  NO: 'bg-surface-container-highest text-on-surface-variant'
}

@Component({
  selector: 'portal-group-appointment-card',
  templateUrl: './group-appointment-card.component.html',
  imports: [
    DatePipe,
    RouterLink,
    MatButton,
    MatFormFieldModule,
    MatIcon,
    MatSelectModule,
    TranslatePipe,
    AccountDisplayNamePipe,
    EventDateTileComponent,
    RoomBookingStatusComponent,
    GroupAppointmentAnswersComponent,
    GroupLineupComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupAppointmentCardComponent {
  private service = inject(GroupAppointmentService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly appointment = input.required<GroupAppointmentInfo>()
  readonly scope = input.required<GroupScope>()
  readonly canMail = input(false)
  readonly changed = output<GroupAppointmentInfo>()
  readonly failed = output<void>()

  readonly reminders = APPOINTMENT_REMINDERS
  readonly icons = ANSWER_ICONS
  readonly processing = signal(false)
  readonly asking = signal(false)
  readonly expanded = signal(false)

  readonly canceled = computed(() => this.appointment().status === 'CANCELED')
  readonly worship = computed(() => this.appointment().service)
  readonly answers = computed<AppointmentAnswer[]>(() => (this.appointment().maybeAllowed ? ['YES', 'MAYBE', 'NO'] : ['YES', 'NO']))
  readonly style = computed(() => ANSWER_STYLES[this.appointment().ownAnswer ?? 'OPEN'])
  readonly progress = computed(() => getProgress(this.appointment().yes, this.appointment().needed ?? 1))
  readonly showReminder = computed(() => {
    const { canAnswer, ownAnswer } = this.appointment()
    return canAnswer && (ownAnswer === 'YES' || ownAnswer === 'MAYBE')
  })
  readonly othersOpen = computed(() => this.appointment().open > (this.appointment().ownAnswer === 'OPEN' ? 1 : 0))
  readonly counts = computed(() => {
    const { yes, maybe, no, open, maybeAllowed } = this.appointment()
    const counts: { answer: AppointmentAnswer; count: number }[] = [
      { answer: 'YES', count: yes },
      { answer: 'MAYBE', count: maybe },
      { answer: 'NO', count: no },
      { answer: 'OPEN', count: open }
    ]
    return counts.filter((c) => c.answer !== 'MAYBE' || maybeAllowed)
  })

  answer(value: AppointmentAnswer) {
    this.send(this.appointment().ownAnswer === value ? 'OPEN' : value, null)
  }

  setReminder(reminder: AppointmentReminder) {
    this.send(this.appointment().ownAnswer ?? 'OPEN', reminder)
  }

  askOpen() {
    const { groupId, id } = this.appointment()
    this.run(this.service.askOpen(groupId, id), 'appointment.message.asked')
  }

  toggleAnswers() {
    this.expanded.update((value) => !value)
  }

  toggleCancel() {
    this.asking.update((value) => !value)
  }

  cancel() {
    const { groupId, id } = this.appointment()
    this.run(this.service.cancelAppointment(groupId, id), 'appointment.message.canceled')
  }

  private send(answer: AppointmentAnswer, reminder: AppointmentReminder | null) {
    const { groupId, id } = this.appointment()
    this.run(this.service.answer(groupId, id, { answer, reminder }), 'appointment.message.answered')
  }

  private run(action: Observable<GroupAppointmentInfo>, message: string) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: (result) => {
        this.processing.set(false)
        this.asking.set(false)
        this.toast.success(this.translate.instant(message))
        this.changed.emit(result)
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('action.error'))
        this.failed.emit()
      }
    })
  }
}
