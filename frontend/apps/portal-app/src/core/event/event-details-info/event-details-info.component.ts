import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { EventInfo } from '@open-event/core'
import { EventDateTileComponent, getCategoryStyle } from '@open-event/ui'
import { EventFactRowComponent } from '../event-fact-row/event-fact-row.component'

@Component({
  selector: 'portal-event-details-info',
  templateUrl: './event-details-info.component.html',
  styleUrl: './event-details-info.component.scss',
  imports: [MatIcon, TranslatePipe, EventDateTileComponent, EventFactRowComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventDetailsInfoComponent {
  info = input.required<EventInfo>()

  readonly categories = computed(() => this.info().categories.map((c) => ({ name: c.name, ...getCategoryStyle(c.name) })))
  readonly audiences = computed(() => this.info().audiences.map((a) => a.name).join(', '))
  readonly canceled = computed(() => this.info().event.status === 'CANCELED')
  readonly ended = computed(() => this.info().event.status === 'ENDED')
}
