import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core'
import { DatePipe } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { getCategoryStyle } from '../../category/category-style'
import { EventBoardEntry } from '../event-board.api'
import { EventDateTileComponent } from '../event-date-tile/event-date-tile.component'

@Component({
  selector: 'lib-event-board-row',
  templateUrl: './event-row.component.html',
  styleUrl: './event-row.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterLink, DatePipe, MatIcon, MatButton, MatIconButton, TranslatePipe, EventDateTileComponent]
})
export class EventBoardRowComponent {
  data = input.required<EventBoardEntry>()
  bookmarkable = input(false)

  bookmarkToggle = output<void>()
  participationCancel = output<void>()

  readonly link = computed(() => this.data().link)
  readonly title = computed(() => this.data().title)
  readonly shortText = computed(() => this.data().shortText)
  readonly owner = computed(() => this.data().owner)
  readonly start = computed(() => this.data().start)
  readonly finish = computed(() => this.data().finish)
  readonly hasLocation = computed(() => this.data().hasLocation)
  readonly city = computed(() => this.data().city)
  readonly street = computed(() => this.data().street ?? '')
  readonly category = computed(() => this.data().categories[0] ?? '')
  readonly audiences = computed(() => this.data().audiences)
  readonly featured = computed(() => this.data().featured)
  readonly bookmarked = computed(() => this.data().bookmarked ?? false)
  readonly canceled = computed(() => this.data().status === 'CANCELED')
  readonly ended = computed(() => this.data().status === 'ENDED')
  readonly isRegistered = computed(() => this.data().isRegistered)
  readonly tickets = computed(() => (this.canceled() ? undefined : this.data().tickets))
  readonly participation = computed(() => (this.canceled() || this.ended() ? undefined : this.data().participation))
  readonly participationIcon = computed(() => ({ CONFIRMED: 'check', REQUESTED: 'schedule', WAITING_LIST: 'hourglass_top' })[this.participation() ?? 'CONFIRMED'])
  readonly participationLabel = computed(() => (this.participation() ? 'registration.own.' + this.participation() : 'registration.bookbar.registered'))
  readonly cancelable = computed(() => !!this.participation() && !!this.data().cancelable)
  readonly hasRegistration = computed(() => this.data().maxGuestAmount > 0)
  readonly remaining = computed(() => this.data().remainingSpace)
  readonly full = computed(() => this.hasRegistration() && !this.data().hasSpaceLeft)
  readonly low = computed(() => this.remaining() <= this.data().maxGuestAmount * 0.2)
  readonly fillPct = computed(() => (1 - this.remaining() / this.data().maxGuestAmount) * 100)
  readonly style = computed(() => getCategoryStyle(this.category()))
}
