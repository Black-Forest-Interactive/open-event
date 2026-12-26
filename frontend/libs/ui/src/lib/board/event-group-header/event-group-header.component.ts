import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { DatePipe } from '@angular/common'
import { TranslatePipe } from '@ngx-translate/core'
import { EventGroup } from '../event-group'

@Component({
  selector: 'lib-event-group-header',
  templateUrl: './event-group-header.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [DatePipe, TranslatePipe]
})
export class EventGroupHeaderComponent {
  group = input.required<EventGroup<unknown>>()

  readonly label = computed(() => this.group().label)
  readonly start = computed(() => this.group().start)
  readonly end = computed(() => this.group().end)
}
