import { Component, computed, input, output, ChangeDetectionStrategy } from '@angular/core'
import { EventInfo, Participant, TicketSettings } from '@open-event/core'
import { RegistrationStatusComponent } from '@open-event/ui'
import { TranslatePipe } from '@ngx-translate/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu'
import { RouterLink } from '@angular/router'

@Component({
  selector: 'portal-registration-details',
  templateUrl: './registration-details.component.html',
  styleUrl: './registration-details.component.scss',
  imports: [RegistrationStatusComponent, TranslatePipe, MatButton, MatIconButton, MatIcon, MatMenu, MatMenuItem, MatMenuTrigger, RouterLink],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RegistrationDetailsComponent {
  info = input.required<EventInfo>()
  userParticipant = input<Participant | undefined>(undefined)
  reloading = input(false)
  ticketSettings = input<TicketSettings | undefined>(undefined)
  cancelable = input(true)

  participate = output<void>()
  edit = output<void>()
  cancelParticipation = output<void>()
  broadcast = output<void>()
  promote = output<void>()
  publish = output<void>()
  duplicate = output<void>()
  admin = output<void>()
  cancelEvent = output<void>()
  deleteEvent = output<void>()

  readonly event = computed(() => this.info().event)
  readonly canEdit = computed(() => this.info().canEdit)
  readonly published = computed(() => this.event().published)
  readonly readOnly = computed(() => this.event().status === 'ENDED' || this.event().status === 'CANCELED')
  readonly canScan = computed(() => !!this.info().canScanTickets && !this.readOnly())
  readonly registration = computed(() => this.info().registration)
  private taken = computed(() => this.registration()?.participants.filter((p) => !p.waitingList).reduce((sum, p) => sum + p.size, 0) ?? 0)
  private capacity = computed(() => this.registration()?.registration.maxGuestAmount ?? 0)
  readonly isFull = computed(() => this.taken() + (this.registration()?.heldPlaces ?? 0) >= this.capacity())
  readonly ticketsEnabled = computed(() => !!this.registration()?.registration.ticketsEnabled)
  readonly soldOut = computed(() => this.isFull() && this.ticketSettings()?.waitingList === false)
  readonly actionKey = computed(() => {
    if (!this.isFull()) return this.ticketsEnabled() ? 'ticket.action.book' : 'registration.action.participate'
    return this.soldOut() ? 'registration.availability.soldOut' : 'registration.action.joinWaitlist'
  })
  readonly waitlistPosition = computed(() => {
    const participant = this.userParticipant()
    if (!participant?.waitingList) return 0
    const waitlist = (this.registration()?.participants ?? []).filter((p) => p.waitingList).sort((a, b) => a.rank - b.rank)
    return waitlist.findIndex((p) => p.id === participant.id) + 1
  })
}
