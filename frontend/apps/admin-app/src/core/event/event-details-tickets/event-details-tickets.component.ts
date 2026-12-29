import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, output, resource, signal } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatCard } from '@angular/material/card'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { TicketService } from '@open-event/admin'
import { EventInfo, getTicketRows, getTicketStatistic, Ticket, TicketRevokeRequest } from '@open-event/core'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { TicketListComponent } from '@open-event/ui'

@Component({
  selector: 'admin-event-details-tickets',
  templateUrl: './event-details-tickets.component.html',
  imports: [MatButton, MatCard, TranslatePipe, LoadingBarComponent, TicketListComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventDetailsTicketsComponent {
  event = input.required<EventInfo>()
  changed = output<void>()
  private service = inject(TicketService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)

  private ticketResource = resource({
    params: () => this.event().registration ?? undefined,
    loader: (p) => toPromise(this.service.getTickets(p.params.registration.id), p.abortSignal)
  })
  private tickets = linkedSignal<Ticket[] | undefined, Ticket[] | undefined>({
    source: () => (this.ticketResource.hasValue() ? this.ticketResource.value() : undefined),
    computation: (tickets, previous) => tickets ?? previous?.value
  })
  private participants = computed(() => this.event().registration?.participants ?? [])

  readonly processing = signal(false)
  readonly loading = this.ticketResource.isLoading
  readonly failed = computed(() => !!this.ticketResource.error())
  readonly loaded = computed(() => !!this.tickets())
  readonly active = computed(() => this.event().event.status === 'ACTIVE')
  readonly rows = computed(() => getTicketRows(this.tickets() ?? [], this.participants()))
  readonly figures = computed(() => {
    const { issued, checkedIn, open, canceled, revoked } = getTicketStatistic(this.rows(), this.participants())
    return Object.entries({ issued, checkedIn, open, canceled, revoked }).map(([key, value]) => ({ key, value }))
  })

  reload() {
    this.ticketResource.reload()
  }

  revoke(ticketIds: number[]) {
    const id = this.event().registration?.registration.id
    if (!id || this.processing()) return
    this.processing.set(true)
    this.service.revokeTickets(id, new TicketRevokeRequest(ticketIds)).subscribe({
      next: () => this.finish('ticket.overview.revoke.done', true),
      error: () => this.finish('ticket.overview.revoke.failed', false)
    })
  }

  private finish(messageKey: string, success: boolean) {
    this.translate.get(messageKey).subscribe((msg) => (success ? this.toast.success(msg) : this.toast.error(msg)))
    this.processing.set(false)
    this.changed.emit()
  }
}
