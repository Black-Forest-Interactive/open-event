import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe } from '@ngx-translate/core'
import { TicketContact } from '@open-event/core'
import { EventService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { SeatMapComponent, StepperInputComponent } from '@open-event/ui'
import { map } from 'rxjs'
import { EventReservationStore } from './event-reservation.store'
import { countStanding } from './event-reservation.util'

const EMAIL = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$/

@Component({
  selector: 'portal-event-reservation',
  templateUrl: './event-reservation.component.html',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatIconButton,
    MatFormField,
    MatLabel,
    MatIcon,
    MatInput,
    MatTooltip,
    TranslatePipe,
    LoadingBarComponent,
    SeatMapComponent,
    StepperInputComponent
  ],
  providers: [EventReservationStore],
  host: { '(window:beforeunload)': 'warnIfSaving($event)' },
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventReservationComponent {
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private eventService = inject(EventService)
  readonly store = inject(EventReservationStore)

  private eventId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private infoResource = resource({
    params: this.eventId,
    loader: (p) => toPromise(this.eventService.getEventInfo(p.params), p.abortSignal)
  })
  readonly event = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  readonly allowed = computed(() => !!this.event()?.canEdit)
  readonly closed = computed(() => ['CANCELED', 'ENDED'].includes(this.event()?.event.status ?? ''))
  readonly reloading = computed(() => this.infoResource.isLoading() || this.store.loading() || this.store.saving())
  readonly failed = computed(() => !!this.infoResource.error() || this.store.failed())

  readonly issuing = signal<number | undefined>(undefined)
  readonly removing = signal<number | undefined>(undefined)
  readonly name = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^[^<>]*\S[^<>]*$/)] })
  readonly contact = new FormGroup({
    firstName: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^[^<>]*\S[^<>]*$/)] }),
    lastName: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^[^<>]*\S[^<>]*$/)] }),
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(EMAIL)] })
  })

  readonly standing = computed(() => {
    const info = this.store.info()
    const reservations = this.store.reservations()
    const active = reservations.filter((r) => r.id === this.store.activeId())
    if (!info || active.length === 0) return []
    return info.standing.map((s) => {
      const value = countStanding(active, s.blockId)
      const others = countStanding(reservations, s.blockId) - value
      return { ...s, name: info.plan.blocks.find((b) => b.id === s.blockId)?.name ?? '', value, max: Math.max(value, s.free - others), left: Math.max(0, s.free - others - value) }
    })
  })
  readonly activeOwner = computed(() => this.store.owners().get(this.store.activeId() ?? 0))
  readonly summary = computed(() => {
    const summary = this.store.summary()
    return summary ? (['total', 'booked', 'reserved', 'free'] as const).map((key) => ({ key, value: summary[key] })) : []
  })

  constructor() {
    effect(() => {
      if (this.allowed()) this.store.eventId.set(this.eventId())
    })
  }

  warnIfSaving(event: BeforeUnloadEvent) {
    if (this.store.saving()) event.preventDefault()
  }

  back() {
    this.location.back()
  }

  reload() {
    if (this.infoResource.error()) this.infoResource.reload()
    else this.store.reload()
  }

  create() {
    if (this.name.invalid) return
    this.store.create(this.name.value.trim())
    this.name.reset()
  }

  startIssue(id: number) {
    this.store.activeId.set(id)
    this.removing.set(undefined)
    this.contact.reset()
    this.issuing.set(id)
  }

  issue(id: number) {
    if (this.contact.invalid) return this.contact.markAllAsTouched()
    const { firstName, lastName, email } = this.contact.getRawValue()
    this.store.issue(id, new TicketContact(firstName.trim(), lastName.trim(), email.trim()), () => this.issuing.set(undefined))
  }

  startRemove(id: number) {
    this.issuing.set(undefined)
    this.removing.set(id)
  }

  remove(id: number) {
    this.removing.set(undefined)
    this.store.remove(id)
  }
}
