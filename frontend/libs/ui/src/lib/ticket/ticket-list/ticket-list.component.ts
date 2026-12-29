import { ChangeDetectionStrategy, Component, computed, input, linkedSignal, output, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { TicketRow, TicketState, toLocalDate } from '@open-event/core'
import { AccountDisplayNamePipe } from '../../account/account-display-name.pipe'

type TicketFilter = 'ALL' | TicketState

const PAGE_SIZE = 100
const STATE_STYLES: Record<TicketState, string> = {
  CHECKED_IN: 'bg-tertiary-container text-on-tertiary-container',
  VALID: 'bg-surface-container text-on-surface',
  CANCELED: 'bg-notice text-on-notice',
  REVOKED: 'bg-error-container text-on-error-container'
}

@Component({
  selector: 'lib-ticket-list',
  templateUrl: './ticket-list.component.html',
  imports: [DatePipe, MatButton, MatCheckbox, MatIcon, TranslatePipe, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class TicketListComponent {
  rows = input.required<TicketRow[]>()
  disabled = input(false)
  processing = input(false)
  revoke = output<number[]>()

  readonly filters: TicketFilter[] = ['ALL', 'CHECKED_IN', 'VALID', 'CANCELED', 'REVOKED']
  readonly filter = signal<TicketFilter>('ALL')
  readonly filtered = computed(() => this.rows().filter((r) => this.filter() === 'ALL' || r.state === this.filter()))
  private limit = linkedSignal({ source: this.filter, computation: () => PAGE_SIZE })
  readonly visible = computed(() => this.filtered().slice(0, this.limit()))
  readonly hasPlaces = computed(() => this.rows().some((r) => !!r.ticket.place))
  private selection = signal<number[]>([])
  readonly selected = computed(() =>
    this.visible()
      .filter((r) => r.state === 'VALID' && this.selection().includes(r.ticket.id))
      .map((r) => r.ticket.id)
  )
  readonly confirming = signal(false)
  readonly styles = STATE_STYLES
  readonly toLocalDate = toLocalDate

  setFilter(filter: TicketFilter) {
    this.filter.set(filter)
    this.selection.set([])
    this.confirming.set(false)
  }

  showMore() {
    this.limit.update((limit) => limit + PAGE_SIZE)
  }

  toggle(row: TicketRow) {
    const id = row.ticket.id
    this.selection.update((ids) => (ids.includes(id) ? ids.filter((i) => i !== id) : [...ids, id]))
    this.confirming.set(false)
  }

  submit() {
    if (this.processing() || this.selected().length === 0) return
    this.confirming.set(false)
    this.revoke.emit(this.selected())
  }
}
