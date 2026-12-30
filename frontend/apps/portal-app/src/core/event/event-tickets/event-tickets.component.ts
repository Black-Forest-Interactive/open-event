import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { ParticipantCancelRequest, Ticket, TicketNameChangeRequest } from '@open-event/core'
import { EventService, RegistrationService, TicketService } from '@open-event/portal'
import { download, LoadingBarComponent, toPromise } from '@open-event/shared'
import { EventStripComponent, QrCodeComponent } from '@open-event/ui'
import { concat, map, Observable, toArray } from 'rxjs'
import { getAdmissionTime, isTicketCancelable } from './event-tickets.util'

@Component({
  selector: 'portal-event-tickets',
  templateUrl: './event-tickets.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIconButton, MatCheckbox, MatFormField, MatLabel, MatIcon, MatInput, TranslatePipe, LoadingBarComponent, EventStripComponent, QrCodeComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventTicketsComponent {
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private eventService = inject(EventService)
  private registrationService = inject(RegistrationService)
  private service = inject(TicketService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)

  private eventId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private infoResource = resource({
    params: this.eventId,
    loader: (p) => toPromise(this.eventService.getEventInfo(p.params), p.abortSignal)
  })
  readonly info = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  private registrationId = computed(() => this.info()?.registration?.registration.id)
  private ticketResource = resource({
    params: this.registrationId,
    loader: (p) => toPromise(this.service.getOwn(p.params), p.abortSignal)
  })
  private settings = computed(() => this.info()?.registration?.ticketSettings ?? undefined)

  readonly booked = signal(!!(this.location.getState() as { booked?: boolean } | null)?.booked)
  readonly processing = signal(false)
  readonly reloading = computed(() => this.infoResource.isLoading() || this.ticketResource.isLoading())
  readonly failed = computed(() => !!this.infoResource.error() || !!this.ticketResource.error())
  readonly loaded = computed(() => this.ticketResource.hasValue())
  readonly tickets = linkedSignal<Ticket[] | undefined, Ticket[]>({
    source: () => (this.ticketResource.hasValue() ? this.ticketResource.value() : undefined),
    computation: (value, previous) => value?.filter((t) => t.status === 'VALID') ?? previous?.value ?? []
  })
  readonly names = linkedSignal<Record<number, string>>(() => Object.fromEntries(this.tickets().map((t) => [t.id, t.name])))
  private position = signal(0)
  readonly index = computed(() => Math.min(this.position(), Math.max(0, this.tickets().length - 1)))
  readonly ticket = computed<Ticket | undefined>(() => this.tickets()[this.index()])
  readonly changedNames = computed(() => this.tickets().filter((t) => this.getName(t).length > 0 && this.getName(t) !== t.name))
  readonly place = computed(() => {
    const location = this.info()?.location
    if (!location) return ''
    const city = `${location.zip} ${location.city}`
    return location.addressHidden ? city : `${location.street} ${location.streetNumber}, ${city}`
  })
  readonly admission = computed(() => {
    const info = this.info()
    return info ? getAdmissionTime(info.event, this.settings()) : undefined
  })

  readonly returning = signal(false)
  readonly selected = signal<number[]>([])
  readonly returnable = computed(() => this.tickets().filter((t) => !t.checkedIn))
  readonly cancelable = computed(() => {
    const info = this.info()
    const settings = this.settings()
    if (!info || !settings || this.returnable().length === 0) return false
    return info.event.status === 'ACTIVE' && isTicketCancelable(info.event, settings)
  })
  readonly allSelected = computed(() => this.selected().length === this.tickets().length)

  back() {
    this.location.back()
  }

  reload() {
    if (this.infoResource.error()) this.infoResource.reload()
    else this.ticketResource.reload()
  }

  show(index: number) {
    this.position.set(index)
  }

  setName(ticket: Ticket, name: string) {
    this.names.update((names) => ({ ...names, [ticket.id]: name }))
  }

  saveNames() {
    const id = this.registrationId()
    if (!id || this.changedNames().length === 0) return
    const requests = this.changedNames().map((t) => this.service.setName(id, t.id, new TicketNameChangeRequest(this.getName(t))))
    this.execute(concat(...requests).pipe(toArray()), 'ticket.message.named')
  }

  savePdf() {
    const id = this.registrationId()
    if (!id || this.processing()) return
    this.processing.set(true)
    this.service.getOwnPdf(id).subscribe({
      next: (response) => {
        this.processing.set(false)
        download(response)
      },
      error: () => {
        this.processing.set(false)
        this.translate.get('ticket.message.pdfFailed').subscribe((msg) => this.toast.error(msg))
      }
    })
  }

  startReturn() {
    this.booked.set(false)
    this.selected.set(this.returnable().map((t) => t.id))
    this.returning.set(true)
  }

  toggle(ticket: Ticket) {
    this.selected.update((ids) => (ids.includes(ticket.id) ? ids.filter((id) => id !== ticket.id) : [...ids, ticket.id]))
  }

  confirmReturn() {
    const id = this.registrationId()
    if (!id || this.selected().length === 0) return
    const request: Observable<unknown> = this.allSelected()
      ? this.registrationService.cancelParticipant(id, new ParticipantCancelRequest(''))
      : this.service.returnTickets(id, { ticketIds: this.selected() })
    this.execute(request, 'ticket.message.returned')
  }

  private getName(ticket: Ticket): string {
    return (this.names()[ticket.id] ?? '').trim()
  }

  private execute(request: Observable<unknown>, messageKey: string) {
    if (this.processing()) return
    this.processing.set(true)
    request.subscribe({
      next: () => {
        this.translate.get(messageKey).subscribe((msg) => this.toast.success(msg))
        this.finish()
      },
      error: () => {
        this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
        this.finish()
      }
    })
  }

  private finish() {
    this.processing.set(false)
    this.returning.set(false)
    this.ticketResource.reload()
  }
}
