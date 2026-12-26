import { ChangeDetectionStrategy, Component, input } from '@angular/core'
import { DatePipe } from '@angular/common'
import { EventDateTileComponent } from '../event-date-tile/event-date-tile.component'

@Component({
  selector: 'lib-event-strip',
  templateUrl: './event-strip.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [DatePipe, EventDateTileComponent]
})
export class EventStripComponent {
  title = input.required<string>()
  start = input.required<string>()
  finish = input.required<string>()
  category = input('')
}
