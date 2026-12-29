import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { getTicketRows, getTicketStatistic, TicketRevokeRequest, toLocalDate } from '@open-event/core'
import { EventService, TicketService } from '@open-event/portal'
import { downloadCsv, LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, getAdmissionOptions, getCancelOptions, getMaxOptions, TicketListComponent } from '@open-event/ui'
import { catchError, map, of } from 'rxjs'
import { getPercentage } from '../event-admission/event-admission.util'
import { PortalEventPlaceAPI } from '../event-booking/event-place.api'
import { getAdmissionTime, isAdmissionRunning } from '../event-tickets/event-tickets.util'
import { getCheckInHistory, getOccupancy } from './event-ticket-overview.util'

@Component({
  selector: 'portal-event-ticket-overview',
  templateUrl: './event-ticket-overview.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIconButton, MatIcon, MatTooltip, TranslatePipe, LoadingBarComponent, TicketListComponent],
  providers: [DatePipe, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventTicketOverviewComponent {
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private eventService = inject(EventService)
  private service = inject(TicketService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)
  private datePipe = inject(DatePipe)
  private placeAPI = inject(PortalEventPlaceAPI)
  private displayName = inject(AccountDisplayNamePipe)

  private eventId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private infoResource = resource({
    params: this.eventId,
    loader: (p) => toPromise(this.eventService.getEventInfo(p.params), p.abortSignal)
  })
  readonly info = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  readonly allowed = computed(() => !!this.info()?.canEdit && !!this.info()?.registration?.registration.ticketsEnabled)
  private registrationId = computed(() => (this.allowed() ? this.info()?.registration?.registration.id : undefined))
  private ticketResource = resource({
    params: this.registrationId,
    loader: (p) => toPromise(this.service.getTickets(p.params), p.abortSignal)
  })
  private placeResource = resource({
    params: () => (this.registrationId() ? this.eventId() : undefined),
    loader: (p) => toPromise(this.placeAPI.getInfo(p.params.toString()).pipe(catchError(() => of(null))), p.abortSignal)
  })
  private participants = computed(() => this.info()?.registration?.participants ?? [])

  readonly processing = signal(false)
  readonly reloading = computed(() => this.infoResource.isLoading() || this.ticketResource.isLoading())
  readonly failed = computed(() => !!this.infoResource.error() || !!this.ticketResource.error())
  readonly loaded = computed(() => this.ticketResource.hasValue())
  readonly rows = computed(() => getTicketRows(this.ticketResource.hasValue() ? this.ticketResource.value() : [], this.participants()))
  readonly statistic = computed(() => getTicketStatistic(this.rows(), this.participants()))
  readonly history = computed(() => getCheckInHistory(this.rows()))
  readonly seatSelection = computed(() => this.placeResource.hasValue() && !!this.placeResource.value())
  readonly occupancy = computed(() => getOccupancy(this.placeResource.hasValue() ? this.placeResource.value() : null, this.rows()))
  readonly percentage = computed(() => getPercentage(this.statistic().checkedIn, this.statistic().issued))
  readonly capacity = computed(() => this.info()?.registration?.registration.maxGuestAmount ?? 0)
  readonly active = computed(() => this.info()?.event.status === 'ACTIVE')

  readonly settings = computed(() => this.info()?.registration?.ticketSettings ?? undefined)
  readonly admissionTime = computed(() => {
    const info = this.info()
    return info ? getAdmissionTime(info.event, this.settings()) : undefined
  })
  readonly admissionRunning = computed(() => {
    const info = this.info()
    return !!info && isAdmissionRunning(info.event, this.settings())
  })
  readonly cancelOption = computed(() => getCancelOptions(this.settings()?.cancelMinutes ?? null).find((o) => o.value === (this.settings()?.cancelMinutes ?? null)))
  readonly admissionOption = computed(() => getAdmissionOptions(this.settings()?.admissionMinutes ?? null).find((o) => o.value === (this.settings()?.admissionMinutes ?? null)))
  readonly maxOption = computed(() => getMaxOptions(this.settings()?.maxPerRegistration ?? null).find((o) => o.value === (this.settings()?.maxPerRegistration ?? null)))

  back() {
    this.location.back()
  }

  reload() {
    this.infoResource.reload()
    this.ticketResource.reload()
  }

  revoke(ticketIds: number[]) {
    const id = this.registrationId()
    if (!id || this.processing()) return
    this.processing.set(true)
    this.service.revokeTickets(id, new TicketRevokeRequest(ticketIds)).subscribe({
      next: () => this.finish('ticket.overview.revoke.done', true),
      error: () => this.finish('action.error', false)
    })
  }

  exportCsv() {
    const label = (key: string): string => this.translate.instant(key)
    const header = [
      'ticket.overview.column.ticket',
      'ticket.own.name',
      'ticket.overview.column.place',
      'ticket.admission.bookedBy',
      'ticket.overview.column.status',
      'ticket.overview.column.checkIn',
      'ticket.overview.column.entrance'
    ].map(label)
    const rows = this.rows().map((r) => [
      r.ticket.code,
      r.ticket.name,
      r.ticket.place ? this.translate.instant('ticket.place.type.' + r.ticket.place.type, { label: r.ticket.place.label }) : '',
      r.bookedBy ? this.displayName.transform(r.bookedBy) : '',
      label('ticket.overview.state.' + r.state),
      r.ticket.checkedIn ? (this.datePipe.transform(toLocalDate(r.ticket.checkedIn), 'dd.MM.yyyy HH:mm') ?? '') : '',
      r.ticket.entrance
    ])
    downloadCsv([header, ...rows], `tickets-${this.eventId()}.csv`)
  }

  private finish(messageKey: string, success: boolean) {
    this.translate.get(messageKey).subscribe((msg) => (success ? this.toast.success(msg) : this.toast.error(msg)))
    this.processing.set(false)
    this.reload()
  }
}
