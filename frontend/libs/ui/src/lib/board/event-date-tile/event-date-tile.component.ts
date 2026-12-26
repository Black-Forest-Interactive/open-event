import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { DatePipe } from '@angular/common'
import { getCategoryStyle } from '../../category/category-style'

@Component({
  selector: 'lib-event-date-tile',
  templateUrl: './event-date-tile.component.html',
  styleUrl: './event-date-tile.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [DatePipe]
})
export class EventDateTileComponent {
  date = input.required<string>()
  category = input('')
  size = input<'sm' | 'md' | 'lg'>('sm')

  readonly style = computed(() => getCategoryStyle(this.category()))
}
