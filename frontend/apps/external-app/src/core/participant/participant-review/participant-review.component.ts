import { ChangeDetectionStrategy, Component, computed, effect, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { map, Observable } from 'rxjs'
import { ParticipantReviewService, PublicParticipantReview, PublicParticipantReviewStatus } from '@open-event/external'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { isNotFound } from '../../event/event-load-error/event-load-error.component'

const STATUS_ICONS: Record<PublicParticipantReviewStatus, string> = {
  OPEN: 'help',
  ACCEPTED: 'check_circle',
  KNOWN: 'how_to_reg',
  REJECTED: 'block'
}

@Component({
  selector: 'app-participant-review',
  templateUrl: './participant-review.component.html',
  imports: [DatePipe, MatButton, MatIcon, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ParticipantReviewComponent {
  private service = inject(ParticipantReviewService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private route = inject(ActivatedRoute)
  private token = toSignal(this.route.paramMap.pipe(map((p) => p.get('token') ?? undefined)))
  private answer = this.route.snapshot.queryParamMap.get('answer')

  private reviewResource = resource({
    params: this.token,
    loader: (p) => toPromise(this.service.getReview(p.params), p.abortSignal)
  })

  readonly loading = this.reviewResource.isLoading
  readonly failed = computed(() => !!this.reviewResource.error())
  readonly notFound = computed(() => isNotFound(this.reviewResource.error()))
  readonly review = linkedSignal<PublicParticipantReview | undefined>(() => (this.reviewResource.hasValue() ? this.reviewResource.value() : undefined))
  readonly icon = computed(() => STATUS_ICONS[this.review()?.status ?? 'OPEN'])
  readonly processing = signal(false)
  readonly rejecting = signal(this.answer === 'REJECTED')

  constructor() {
    effect(() => {
      if (!this.review()?.decidable || !this.answer) return
      const answer = this.answer
      this.answer = null
      if (answer === 'KNOWN' || answer === 'ACCEPTED') this.setTrust(answer)
    })
  }

  reload() {
    this.reviewResource.reload()
  }

  setTrust(value: 'ACCEPTED' | 'KNOWN') {
    const token = this.token()
    if (token) this.run(this.service.setTrust(token, value))
  }

  reject() {
    const token = this.token()
    if (token) this.run(this.service.reject(token))
  }

  private run(action: Observable<PublicParticipantReview>) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: (value) => {
        this.review.set(value)
        this.rejecting.set(false)
        this.processing.set(false)
      },
      error: () => {
        this.toast.error(this.translate.instant('participantReview.failed'))
        this.processing.set(false)
        this.reload()
      }
    })
  }
}
