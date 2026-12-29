import { Component, computed, effect, inject, resource, signal, viewChild, ChangeDetectionStrategy } from '@angular/core'
import { EventInfoComponent } from '../event-info/event-info.component'
import { EventLoadErrorComponent, isNotFound } from '../event-load-error/event-load-error.component'
import { ConfirmationCodeComponent, LoadingBarComponent, toPromise } from '@open-event/shared'
import { MatIcon } from '@angular/material/icon'
import { MatCard } from '@angular/material/card'
import { ActivatedRoute } from '@angular/router'
import { EventService, ExternalParticipantConfirmRequest, ExternalParticipantConfirmResponse } from '@open-event/external'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { MatDialog } from '@angular/material/dialog'
import { HotToastService } from '@ngxpert/hot-toast'
import { toSignal } from '@angular/core/rxjs-interop'
import { map } from 'rxjs'
import { ConfirmParticipationResponseDialogComponent } from '../../participant/confirm-participation-response-dialog/confirm-participation-response-dialog.component'

@Component({
  selector: 'app-event-confirm',
  imports: [EventInfoComponent, EventLoadErrorComponent, LoadingBarComponent, MatCard, MatIcon, TranslatePipe, ConfirmationCodeComponent],
  templateUrl: './event-confirm.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-confirm.component.scss'
})
export class EventConfirmComponent {
  readonly requireValidateCode = computed(() => this.settings()?.requireValidateCode ?? true)
  private service = inject(EventService)
  private translate = inject(TranslateService)
  private route = inject(ActivatedRoute)
  private dialog = inject(MatDialog)
  private hotToast = inject(HotToastService)
  private eventId = toSignal(this.route.paramMap.pipe(map((p) => p.get('id') ?? undefined)))
  private lang = toSignal(this.route.queryParams.pipe(map((p) => p['lang'] as string | undefined)))
  private participantId = toSignal(this.route.queryParams.pipe(map((p) => p['pid'] as string | undefined)))
  private codeInput = viewChild(ConfirmationCodeComponent)
  readonly processing = signal(false)
  private status = signal('')
  private autoConfirmed = false
  readonly ticketsEnabled = computed(() => !!this.event()?.ticketsEnabled)
  readonly result = signal('')
  readonly confirmationPossible = computed(() => {
    if (!this.participantId()) return false
    const s = this.status()
    return s === 'UNCONFIRMED' || s === '' || s === 'FAILED'
  })
  private eventResource = resource({
    params: this.eventId,
    loader: (p) => (p.params ? toPromise(this.service.getEvent(p.params), p.abortSignal) : Promise.resolve(undefined))
  })
  readonly event = computed(() => (this.eventResource.hasValue() ? this.eventResource.value() : undefined))
  private settingsResource = resource({
    loader: (p) => toPromise(this.service.getSettings(), p.abortSignal)
  })
  readonly settings = computed(() => (this.settingsResource.hasValue() ? this.settingsResource.value() : undefined))
  readonly loading = computed(() => this.eventResource.isLoading() || this.settingsResource.isLoading())
  readonly error = this.eventResource.error
  readonly notFound = computed(() => isNotFound(this.error()))

  constructor() {
    this.translate.setFallbackLang('en')

    effect(() => {
      const lang = this.lang()
      if (lang) this.translate.use(lang)
    })

    effect(() => {
      const eventId = this.eventId()
      if (eventId) {
        const status = sessionStorage.getItem(eventId)
        if (status) this.status.set(status)
      }
    })

    effect(() => {
      const settings = this.settings()
      const participantId = this.participantId()
      if (!this.event() || !settings || !participantId || this.autoConfirmed) return
      if (settings.requireValidateCode || !this.confirmationPossible()) return
      this.autoConfirmed = true
      this.confirm('000000', participantId)
    })
  }

  reload() {
    this.eventResource.reload()
  }

  onCodeComplete(code: string) {
    const participantId = this.participantId()
    if (!participantId) return
    this.confirm(code, participantId)
  }

  private confirm(code: string, participantId: string) {
    if (this.processing()) return
    const id = this.eventId()
    if (!id) return
    const request = new ExternalParticipantConfirmRequest(code)
    this.processing.set(true)
    this.service.confirmParticipation(id, participantId, request).subscribe({
      next: (value) => this.handleConfirmationResponse(value),
      error: () => {
        this.processing.set(false)
        this.translate.get('event.message.error').subscribe((t) => this.hotToast.error(t))
      }
    })
  }

  private handleConfirmationResponse(response: ExternalParticipantConfirmResponse) {
    const participant = response.participant
    this.processing.set(false)
    if (this.ticketsEnabled()) this.result.set(participant ? response.status : 'FAILED')
    if (response.status == 'FAILED' || !participant) {
      this.codeInput()?.clearCode()
      if (!this.ticketsEnabled()) this.translate.get('registration.message.error').subscribe((t) => this.hotToast.error(t))
    } else {
      if (!this.ticketsEnabled()) this.dialog.open(ConfirmParticipationResponseDialogComponent, { data: participant, width: 'min(480px, 96vw)', maxWidth: '96vw' })
      this.status.set(response.status)
      const eventId = this.eventId()
      if (eventId) sessionStorage.setItem(eventId, response.status)
    }
    this.eventResource.reload()
  }
}
