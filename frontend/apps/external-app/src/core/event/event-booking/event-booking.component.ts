import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, untracked } from '@angular/core'
import { DatePipe } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatError, MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { EventPlaceService, EventService, ExternalParticipantAddRequest } from '@open-event/external'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { EVENT_PLACE_API, EventBookingPlaceComponent, EventPlaceStore, EventStripComponent, StepperInputComponent } from '@open-event/ui'
import { map } from 'rxjs'
import { EventLoadErrorComponent, isNotFound } from '../event-load-error/event-load-error.component'
import { getAdmissionTime, getMaxTickets, needsWaitingList } from './event-booking.util'

const DATA_STEP = 1
const CONFIRM_STEP = 2

@Component({
  selector: 'app-event-booking',
  templateUrl: './event-booking.component.html',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatIconButton,
    MatCheckbox,
    MatError,
    MatFormField,
    MatLabel,
    MatIcon,
    MatInput,
    TranslatePipe,
    LoadingBarComponent,
    EventLoadErrorComponent,
    EventStripComponent,
    StepperInputComponent,
    EventBookingPlaceComponent
  ],
  providers: [EventPlaceStore, { provide: EVENT_PLACE_API, useExisting: EventPlaceService }],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventBookingComponent {
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private service = inject(EventService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)
  private fb = inject(FormBuilder)
  readonly store = inject(EventPlaceStore)

  readonly eventId = toSignal(this.route.paramMap.pipe(map((p) => p.get('id') ?? undefined)))
  private eventResource = resource({
    params: this.eventId,
    loader: (p) => toPromise(this.service.getEvent(p.params), p.abortSignal)
  })
  readonly loading = computed(() => this.eventResource.isLoading() || this.store.loading())
  readonly error = this.eventResource.error
  readonly notFound = computed(() => isNotFound(this.error()))
  readonly event = computed(() => (this.eventResource.hasValue() ? this.eventResource.value() : undefined))

  readonly steps = ['ticket.booking.step.select', 'ticket.booking.step.data', 'ticket.booking.step.confirm']
  readonly stepIndex = signal(0)
  private requested = signal(1)
  readonly max = computed(() => {
    const event = this.event()
    return event ? getMaxTickets(event) : 1
  })
  readonly count = computed(() => Math.min(this.requested(), this.max()))
  readonly waiting = computed(() => {
    const event = this.event()
    return !!event && needsWaitingList(event, this.count())
  })
  readonly blocked = computed(() => this.waiting() && !this.event()?.waitingListAllowed)
  readonly admission = computed(() => {
    const event = this.event()
    return event ? getAdmissionTime(event) : undefined
  })

  readonly form = this.fb.nonNullable.group({
    firstName: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    phone: ['', [Validators.pattern(/^[0-9+()/\-. ]*$/), Validators.maxLength(50)]]
  })
  private names = signal<string[]>([])
  readonly companions = computed(() => Array.from({ length: this.count() - 1 }, (_, index) => this.names()[index] ?? ''))
  readonly privacyConfirmed = signal(false)
  readonly processing = signal(false)
  readonly sentTo = signal('')
  readonly placeMode = computed(() => (this.store.info() && !this.waiting() ? this.store.mode() : undefined))
  readonly timeLeft = computed(() => {
    const seconds = this.store.secondsLeft()
    return seconds > 0 ? `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}` : undefined
  })
  private placeEventId = computed(() => (this.event()?.ticketsEnabled ? this.eventId() : undefined))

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
      if (!this.store.complete() && !this.processing() && !this.sentTo()) this.stepIndex.set(0)
    })
  }

  back() {
    if (this.stepIndex() === DATA_STEP) this.stepIndex.set(0)
    else this.router.navigate(['/event', this.eventId()]).then()
  }

  reload() {
    this.eventResource.reload()
    const id = this.placeEventId()
    if (id && this.store.failed()) this.store.load(id).then()
  }

  setCount(count: number) {
    this.requested.set(count)
  }

  setName(index: number, name: string) {
    const names = [...this.companions()]
    names[index] = name
    this.names.set(names)
  }

  next() {
    if (!this.blocked() && this.store.complete()) this.stepIndex.set(DATA_STEP)
  }

  submit() {
    this.form.markAllAsTouched()
    const id = this.eventId()
    if (!id || this.form.invalid || this.processing() || this.blocked() || !this.privacyConfirmed() || !this.store.complete()) return
    const { firstName, lastName, email, phone } = this.form.getRawValue()
    const names = this.waiting() ? [] : [`${firstName.trim()} ${lastName.trim()}`, ...this.companions()]
    const request = new ExternalParticipantAddRequest(firstName.trim(), lastName.trim(), email, phone, '', this.count(), true, names, this.waiting() ? null : this.store.getToken())
    this.processing.set(true)
    this.store.pause()
    this.service.requestParticipation(id, request, this.translate.currentLang() ?? '').subscribe({
      next: (response) => {
        if (response.status === 'FAILED') return this.fail()
        sessionStorage.removeItem(id)
        this.sentTo.set(email)
        this.store.consume()
        this.processing.set(false)
        this.stepIndex.set(CONFIRM_STEP)
      },
      error: () => this.fail()
    })
  }

  private fail() {
    this.processing.set(false)
    this.stepIndex.set(0)
    this.reload()
    this.store.resume().then()
    this.translate.get('ticket.booking.failed').subscribe((msg) => this.toast.error(msg))
  }
}
