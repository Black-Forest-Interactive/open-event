import { ChangeDetectionStrategy, Component, computed, effect, inject, linkedSignal, resource, signal, untracked } from '@angular/core'
import { DatePipe } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, Router } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { map } from 'rxjs'
import { AppointmentService, PublicAppointment, PublicAppointmentAnswer } from '@open-event/external'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AppointmentProgramComponent } from '../appointment-program/appointment-program.component'
import { isNotFound } from '../../event/event-load-error/event-load-error.component'

const ANSWER_ICONS: Record<PublicAppointmentAnswer, string> = { OPEN: 'schedule', YES: 'check', MAYBE: 'help', NO: 'close' }

@Component({
  selector: 'app-appointment-answer',
  templateUrl: './appointment-answer.component.html',
  imports: [DatePipe, MatButton, MatIcon, TranslatePipe, LoadingBarComponent, AppointmentProgramComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AppointmentAnswerComponent {
  private service = inject(AppointmentService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private token = toSignal(this.route.paramMap.pipe(map((p) => p.get('token') ?? undefined)))

  private appointmentResource = resource({
    params: this.token,
    loader: (p) => toPromise(this.service.getAppointment(p.params), p.abortSignal)
  })

  readonly icons = ANSWER_ICONS
  readonly loading = this.appointmentResource.isLoading
  readonly processing = signal(false)
  readonly failed = computed(() => !!this.appointmentResource.error())
  readonly notFound = computed(() => isNotFound(this.appointmentResource.error()))
  readonly appointment = linkedSignal<PublicAppointment | undefined>(() => (this.appointmentResource.hasValue() ? this.appointmentResource.value() : undefined))
  readonly answers = computed<PublicAppointmentAnswer[]>(() => (this.appointment()?.maybeAllowed ? ['YES', 'MAYBE', 'NO'] : ['YES', 'NO']))
  readonly canceled = computed(() => this.appointment()?.status === 'CANCELED')

  constructor() {
    effect(() => {
      if (!this.appointmentResource.hasValue()) return
      untracked(() => this.answerFromMail())
    })
  }

  private answerFromMail() {
    const value = this.answers().find((a) => a === this.route.snapshot.queryParamMap.get('answer'))
    if (!value) return
    this.router.navigate([], { relativeTo: this.route, replaceUrl: true })
    if (this.appointment()?.canAnswer) this.answer(value)
  }

  reload() {
    this.appointmentResource.reload()
  }

  answer(value: PublicAppointmentAnswer) {
    const token = this.token()
    if (!token || this.processing() || this.appointment()?.answer === value) return
    this.processing.set(true)
    this.service.answer(token, value).subscribe({
      next: (result) => {
        this.appointment.set(result)
        this.processing.set(false)
      },
      error: () => {
        this.toast.error(this.translate.instant('appointment.failed'))
        this.processing.set(false)
        this.reload()
      }
    })
  }
}
