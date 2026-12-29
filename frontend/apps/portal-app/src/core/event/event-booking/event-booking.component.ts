import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, untracked } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { ParticipateRequest } from '@open-event/core'
import { EventService, RegistrationService } from '@open-event/portal'
import { AuthService, LoadingBarComponent, toPromise } from '@open-event/shared'
import { EVENT_PLACE_API, EventBookingPlaceComponent, EventPlaceStore, EventStripComponent, StepperInputComponent } from '@open-event/ui'
import { map } from 'rxjs'
import { getMaxTickets, getRemainingPlaces, getTicketLimit, needsWaitingList } from '../../registration/registration.util'
import { EventNavigationService } from '../event-navigation.service'
import { getAdmissionTime } from '../event-tickets/event-tickets.util'
import { PortalEventPlaceAPI } from './event-place.api'

@Component({
  selector: 'portal-event-booking',
  templateUrl: './event-booking.component.html',
  imports: [
    DatePipe,
    RouterLink,
    MatButton,
    MatIconButton,
    MatCheckbox,
    MatFormField,
    MatLabel,
    MatIcon,
    MatInput,
    TranslatePipe,
    LoadingBarComponent,
    EventStripComponent,
    StepperInputComponent,
    EventBookingPlaceComponent
  ],
  providers: [EventPlaceStore, { provide: EVENT_PLACE_API, useExisting: PortalEventPlaceAPI }],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventBookingComponent {
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private location = inject(Location)
  private eventService = inject(EventService)
  private registrationService = inject(RegistrationService)
  private authService = inject(AuthService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)
  readonly store = inject(EventPlaceStore)

  private eventId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private infoResource = resource({
    params: this.eventId,
    loader: (p) => toPromise(this.eventService.getEventInfo(p.params), p.abortSignal)
  })
  readonly reloading = computed(() => this.infoResource.isLoading() || this.store.loading())
  readonly failed = computed(() => !!this.infoResource.error() || this.store.failed())
  readonly info = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  private registration = computed(() => this.info()?.registration)
  readonly booked = computed(() => {
    const email = this.authService.getPrincipal()?.email.toLowerCase()
    return !!this.registration()?.participants.some((p) => p.author.email.toLowerCase() === email)
  })
  readonly bookable = computed(() => {
    const info = this.info()
    return !!info?.registration?.registration.ticketsEnabled && info.event.status === 'ACTIVE' && !info.canEdit && !this.booked()
  })

  readonly steps = ['ticket.booking.step.select', 'ticket.booking.step.data', 'ticket.booking.step.done']
  readonly stepIndex = signal(0)
  private requested = signal(1)
  readonly limit = computed(() => getTicketLimit(this.registration()))
  readonly max = computed(() => getMaxTickets(this.registration()))
  readonly count = computed(() => Math.min(this.requested(), this.max()))
  readonly remaining = computed(() => getRemainingPlaces(this.registration()))
  readonly waiting = computed(() => {
    const registration = this.registration()
    return !!registration && needsWaitingList(registration, this.count())
  })
  readonly blocked = computed(() => this.waiting() && this.registration()?.ticketSettings?.waitingList === false)
  readonly admission = computed(() => {
    const info = this.info()
    return info ? getAdmissionTime(info.event, info.registration?.ticketSettings ?? undefined) : undefined
  })

  readonly email = this.authService.getPrincipal()?.email ?? ''
  private names = signal<string[]>([this.getOwnName()])
  readonly nameFields = computed(() => Array.from({ length: this.count() }, (_, index) => this.names()[index] ?? ''))
  readonly note = signal('')
  readonly privacyConfirmed = signal(false)
  readonly processing = signal(false)
  readonly placeMode = computed(() => (this.store.info() && !this.waiting() ? this.store.mode() : undefined))
  readonly timeLeft = computed(() => {
    const seconds = this.store.secondsLeft()
    return seconds > 0 ? `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}` : undefined
  })
  private placeEventId = computed(() => (this.bookable() ? this.info()?.event.id.toString() : undefined))

  constructor() {
    effect(() => {
      const id = this.placeEventId()
      if (id) untracked(() => this.store.load(id))
    })
    effect(() => {
      const count = this.waiting() ? 0 : this.count()
      untracked(() => this.store.setCount(count))
    })
    effect(() => {
      if (!this.store.complete() && !this.processing()) this.stepIndex.set(0)
    })
  }

  back() {
    if (this.stepIndex() > 0) this.stepIndex.set(0)
    else this.location.back()
  }

  reload() {
    this.infoResource.reload()
    const id = this.placeEventId()
    if (id && this.store.failed()) this.store.load(id).then()
  }

  setCount(count: number) {
    this.requested.set(count)
  }

  setName(index: number, name: string) {
    const names = [...this.nameFields()]
    names[index] = name
    this.names.set(names)
  }

  next() {
    if (this.blocked() || !this.store.complete()) return
    this.stepIndex.set(1)
  }

  book() {
    const id = this.registration()?.registration.id
    const eventId = this.info()?.event.id
    if (!id || !eventId || this.processing() || this.blocked() || !this.privacyConfirmed() || !this.store.complete()) return
    this.processing.set(true)
    this.store.pause()
    this.registrationService
      .addParticipant(id, new ParticipateRequest(this.count(), this.note(), true, this.waiting() ? [] : this.nameFields(), this.waiting() ? null : this.store.getToken()))
      .subscribe({
        next: (response) => {
          this.store.consume()
          if (response.status === 'ACCEPTED') EventNavigationService.navigateToBookedTickets(this.router, eventId)
          else this.finishWaiting(eventId)
        },
        error: () => {
          this.processing.set(false)
          this.stepIndex.set(0)
          this.reload()
          this.store.resume().then()
          this.showError('ticket.booking.failed')
        }
      })
  }

  private finishWaiting(eventId: number) {
    this.translate.get('registration.message.waiting').subscribe((msg) => this.toast.info(msg))
    this.router.navigate(['/event/details/' + eventId], { replaceUrl: true }).then()
  }

  private showError(key: string) {
    this.translate.get(key).subscribe((msg) => this.toast.error(msg))
  }

  private getOwnName(): string {
    const principal = this.authService.getPrincipal()
    return [principal?.given_name, principal?.family_name].filter((n) => !!n).join(' ')
  }
}
