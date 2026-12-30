import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { map } from 'rxjs'
import { KidsService, PublicAppointmentAnswer, PublicKidsPoll, PublicKidsPollService } from '@open-event/external'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { isNotFound } from '../../event/event-load-error/event-load-error.component'
import { countOpen, toDays } from '../kids-poll.util'

const ANSWER_ICONS: Record<PublicAppointmentAnswer, string> = { OPEN: 'schedule', YES: 'check', MAYBE: 'help', NO: 'close' }

@Component({
  selector: 'app-kids-poll',
  templateUrl: './kids-poll.component.html',
  imports: [DatePipe, MatButton, MatIcon, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsPollComponent {
  private service = inject(KidsService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private token = toSignal(inject(ActivatedRoute).paramMap.pipe(map((p) => p.get('token') ?? undefined)))

  private pollResource = resource({
    params: this.token,
    loader: (p) => toPromise(this.service.getPoll(p.params), p.abortSignal)
  })

  readonly icons = ANSWER_ICONS
  readonly answers: PublicAppointmentAnswer[] = ['YES', 'MAYBE', 'NO']
  readonly loading = this.pollResource.isLoading
  readonly saving = signal<number | undefined>(undefined)
  readonly failed = computed(() => !!this.pollResource.error())
  readonly notFound = computed(() => isNotFound(this.pollResource.error()))
  readonly poll = linkedSignal<PublicKidsPoll | undefined>(() => (this.pollResource.hasValue() ? this.pollResource.value() : undefined))
  readonly days = computed(() => toDays(this.poll()?.services ?? []))
  readonly open = computed(() => countOpen(this.poll()?.services ?? []))

  reload() {
    this.pollResource.reload()
  }

  answer(service: PublicKidsPollService, value: PublicAppointmentAnswer) {
    const token = this.token()
    if (!token || this.saving() !== undefined) return
    this.saving.set(service.appointmentId)
    this.service.answer(token, service.appointmentId, service.answer === value ? 'OPEN' : value).subscribe({
      next: (result) => {
        this.poll.set(result)
        this.saving.set(undefined)
      },
      error: () => {
        this.toast.error(this.translate.instant('kids.failed'))
        this.saving.set(undefined)
        this.reload()
      }
    })
  }
}
