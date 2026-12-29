import { Component, computed, effect, inject, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { ActivatedRoute, Router } from '@angular/router'
import { Meta, Title } from '@angular/platform-browser'
import { TranslateService } from '@ngx-translate/core'
import { MatDialog } from '@angular/material/dialog'
import { HotToastService } from '@ngxpert/hot-toast'
import { EventService, ExternalParticipantAddRequest, ExternalParticipantChangeResponse } from '@open-event/external'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { EventInfoComponent } from '../event-info/event-info.component'
import { toSignal } from '@angular/core/rxjs-interop'
import { map } from 'rxjs'
import { RequestParticipationDialogComponent } from '../../participant/request-participation-dialog/request-participation-dialog.component'
import { RequestParticipationResponseDialogComponent } from '../../participant/request-participation-response-dialog/request-participation-response-dialog.component'
import { EventLoadErrorComponent, isNotFound } from '../event-load-error/event-load-error.component'
import { EventActionComponent } from '../event-action/event-action.component'
import { isSoldOut, needsWaitingList } from '../event-booking/event-booking.util'
import { MatCard } from '@angular/material/card'
import { TranslatePipe } from '@ngx-translate/core'
import { RegistrationStatusComponent } from '@open-event/ui'

@Component({
  selector: 'app-event',
  imports: [LoadingBarComponent, EventLoadErrorComponent, EventInfoComponent, EventActionComponent, MatCard, TranslatePipe, RegistrationStatusComponent],
  templateUrl: './event.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event.component.scss'
})
export class EventComponent {
  readonly processing = signal(false)
  readonly status = signal('')
  private service = inject(EventService)
  private translate = inject(TranslateService)
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private dialog = inject(MatDialog)
  private hotToast = inject(HotToastService)
  private meta = inject(Meta)
  private title = inject(Title)
  private eventId = toSignal(this.route.paramMap.pipe(map((p) => p.get('id') ?? undefined)))
  private lang = toSignal(this.route.queryParams.pipe(map((p) => p['lang'])))
  private eventResource = resource({
    params: this.eventId,
    loader: (p) => (p.params ? toPromise(this.service.getEvent(p.params), p.abortSignal) : Promise.resolve(undefined))
  })

  readonly event = computed(() => (this.eventResource.hasValue() ? this.eventResource.value() : undefined))
  private venueResource = resource({
    params: () => (this.event()?.hasLocation ? this.eventId() : undefined),
    loader: (p) => toPromise(this.service.getVenue(p.params), p.abortSignal)
  })
  readonly venue = computed(() => (this.venueResource.hasValue() ? this.venueResource.value() : undefined))
  readonly actionKey = computed(() => {
    const event = this.event()
    if (!event?.ticketsEnabled) return 'registration.action.participate'
    if (isSoldOut(event)) return 'registration.availability.soldOut'
    return needsWaitingList(event, 1) ? 'ticket.booking.joinWaitlist' : 'ticket.booking.title'
  })
  readonly soldOut = computed(() => {
    const event = this.event()
    return !!event && isSoldOut(event)
  })
  readonly loading = this.eventResource.isLoading
  readonly error = this.eventResource.error
  readonly notFound = computed(() => isNotFound(this.error()))

  constructor() {
    this.translate.setFallbackLang('de')

    effect(() => {
      const lang = this.lang()
      if (lang) this.translate.use(lang)
    })

    effect(() => {
      const event = this.event()
      if (!event) return
      this.title.setTitle(event.title)
      this.meta.updateTag({ property: 'og:title', content: event.title })
      this.meta.updateTag({ property: 'og:description', content: event.shortText ?? '' })
      this.meta.updateTag({ property: 'og:url', content: window.location.href })
    })

    effect(() => {
      const eventId = this.eventId()
      if (eventId) {
        const status = sessionStorage.getItem(eventId)
        if (status) this.status.set(status)
      }
    })
  }

  reload() {
    this.eventResource.reload()
  }

  participate() {
    if (this.processing()) return
    if (this.event()?.ticketsEnabled) {
      this.router.navigate(['booking'], { relativeTo: this.route }).then()
      return
    }
    const dialogRef = this.dialog.open(RequestParticipationDialogComponent, {
      disableClose: true,
      width: 'min(480px, 96vw)',
      maxWidth: '96vw',
      data: { limit: this.event()?.maxPerRegistration ?? null }
    })
    dialogRef.afterClosed().subscribe((request) => {
      if (request) this.requestParticipate(request)
    })
  }

  private requestParticipate(request: ExternalParticipantAddRequest) {
    if (!this.isValid(request)) return
    const id = this.eventId()
    if (!id) return
    this.processing.set(true)
    this.service.requestParticipation(id, request, this.translate.currentLang() ?? '').subscribe({
      next: (value) => this.handleParticipateResponse(value),
      error: () => {
        this.processing.set(false)
        this.translate.get('event.message.error').subscribe((t) => this.hotToast.error(t))
      }
    })
  }

  private isValid(request: ExternalParticipantAddRequest) {
    if (request.size <= 0) return false
    return request.email.length > 0 || request.mobile.length > 0 || request.phone.length > 0
  }

  private handleParticipateResponse(response: ExternalParticipantChangeResponse) {
    this.processing.set(false)
    if (response.status == 'FAILED') {
      this.translate.get('registration.message.error').subscribe((t) => this.hotToast.error(t))
    } else {
      this.dialog.open(RequestParticipationResponseDialogComponent, { width: 'min(480px, 96vw)', maxWidth: '96vw' })
      this.status.set(response.status)
      const eventId = this.eventId()
      if (eventId) sessionStorage.setItem(eventId, response.status)
    }
    this.eventResource.reload()
  }
}
