import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Ticket, TicketAdmission, TicketCheckInRequest, TicketCheckInResult, toLocalDate } from '@open-event/core'
import { EventService, TicketService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { BoardSearchComponent, QrScannerComponent } from '@open-event/ui'
import { map } from 'rxjs'
import { getPercentage, searchTickets } from './event-admission.util'

const RESULTS = {
  CHECKED_IN: { tone: 'ok', icon: 'check_circle', style: 'bg-tertiary-container text-on-tertiary-container' },
  ALREADY_CHECKED_IN: { tone: 'again', icon: 'replay', style: 'bg-notice text-on-notice' },
  NOT_VALID: { tone: 'no', icon: 'block', style: 'bg-error-container text-on-error-container' },
  UNKNOWN: { tone: 'unknown', icon: 'help', style: 'bg-surface-container text-on-surface' }
} as const

@Component({
  selector: 'portal-event-admission',
  templateUrl: './event-admission.component.html',
  imports: [DatePipe, MatButton, MatIconButton, MatIcon, MatFormField, MatLabel, MatInput, TranslatePipe, LoadingBarComponent, BoardSearchComponent, QrScannerComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventAdmissionComponent {
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private eventService = inject(EventService)
  private service = inject(TicketService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)

  private eventId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private infoResource = resource({
    params: this.eventId,
    loader: (p) => toPromise(this.eventService.getEventInfo(p.params), p.abortSignal)
  })
  readonly info = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  readonly allowed = computed(() => !!this.info()?.canScanTickets)
  private registrationId = computed(() => (this.allowed() ? this.info()?.registration?.registration.id : undefined))
  private admissionResource = resource({
    params: this.registrationId,
    loader: (p) => toPromise(this.service.getAdmission(p.params), p.abortSignal)
  })
  private entranceKey = computed(() => `admission.entrance.${this.eventId()}`)
  readonly query = signal('')
  private searching = computed(() => (this.query().trim() ? this.registrationId() : undefined))
  private ticketResource = resource({
    params: this.searching,
    loader: (p) => toPromise(this.service.getTickets(p.params), p.abortSignal)
  })

  readonly entrance = linkedSignal(() => localStorage.getItem(this.entranceKey()) ?? '')
  readonly processing = signal(false)
  readonly failed = computed(() => !!this.infoResource.error() || !!this.admissionResource.error())
  readonly reloading = computed(() => this.infoResource.isLoading() || this.admissionResource.isLoading() || this.ticketResource.isLoading())
  readonly admission = linkedSignal<TicketAdmission | undefined>(() => (this.admissionResource.hasValue() ? this.admissionResource.value() : undefined))
  readonly percentage = computed(() => getPercentage(this.admission()?.checkedIn ?? 0, this.admission()?.valid ?? 0))
  readonly result = signal<TicketCheckInResult | undefined>(undefined)
  readonly view = computed(() => RESULTS[this.result()?.status ?? 'CHECKED_IN'])
  readonly searchFailed = computed(() => !!this.ticketResource.error())
  readonly searched = computed(() => this.ticketResource.hasValue())
  readonly matches = computed(() => (this.ticketResource.hasValue() ? searchTickets(this.ticketResource.value(), this.query()) : []))
  readonly toLocalDate = toLocalDate

  back() {
    this.location.back()
  }

  reload() {
    if (this.infoResource.error()) this.infoResource.reload()
    else this.admissionResource.reload()
  }

  setEntrance(value: string) {
    this.entrance.set(value)
    if (value.trim()) localStorage.setItem(this.entranceKey(), value.trim())
    else localStorage.removeItem(this.entranceKey())
  }

  next() {
    this.result.set(undefined)
  }

  checkIn(code: string) {
    const id = this.registrationId()
    if (!id || this.processing()) return
    this.processing.set(true)
    this.service.checkIn(id, new TicketCheckInRequest(code, this.entrance().trim())).subscribe({
      next: (result) => {
        this.result.set(result)
        this.admission.set(result.admission)
        this.finish()
      },
      error: () => this.fail()
    })
  }

  revert(ticket: Ticket) {
    const id = this.registrationId()
    if (!id || this.processing()) return
    this.processing.set(true)
    this.service.revertCheckIn(id, ticket.id).subscribe({
      next: () => {
        this.translate.get('ticket.admission.reverted').subscribe((msg) => this.toast.success(msg))
        this.result.set(undefined)
        this.admissionResource.reload()
        this.finish()
      },
      error: () => this.fail()
    })
  }

  private fail() {
    this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
    this.finish()
  }

  private finish() {
    this.processing.set(false)
    if (this.searching()) this.ticketResource.reload()
  }
}
