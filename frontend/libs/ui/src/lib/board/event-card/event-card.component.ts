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
  selector: 'lib-event-card',
  templateUrl: './event-card.component.html',
  styleUrl: './event-card.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterLink, DatePipe, MatIcon, MatButton, MatIconButton, TranslatePipe, EventDateTileComponent]
})
export class EventCardComponent {
  data = input.required<EventBoardEntry>()
  bookmarkable = input(false)

  bookmarkToggle = output<void>()

  readonly link = computed(() => this.data().link)
  readonly title = computed(() => this.data().title)
  readonly shortText = computed(() => this.data().shortText)
  readonly start = computed(() => this.data().start)
  readonly finish = computed(() => this.data().finish)
  readonly hasLocation = computed(() => this.data().hasLocation)
  readonly city = computed(() => this.data().city)
  readonly category = computed(() => this.data().categories[0] ?? '')
  readonly featured = computed(() => this.data().featured)
  readonly bookmarked = computed(() => this.data().bookmarked ?? false)
  readonly canceled = computed(() => this.data().status === 'CANCELED')
  readonly ended = computed(() => this.data().status === 'ENDED')
  readonly isRegistered = computed(() => this.data().isRegistered)
  readonly hasRegistration = computed(() => this.data().maxGuestAmount > 0)
  readonly remaining = computed(() => this.data().remainingSpace)
  readonly full = computed(() => this.hasRegistration() && !this.data().hasSpaceLeft)
  readonly style = computed(() => getCategoryStyle(this.category()))
}
