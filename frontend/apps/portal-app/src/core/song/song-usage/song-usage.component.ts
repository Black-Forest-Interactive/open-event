import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { TranslatePipe } from '@ngx-translate/core'
import { getForgotten, getUsageBars, SongUsage } from '../song-usage.util'

const MAX_BARS = 15
const MAX_FORGOTTEN = 5

@Component({
  selector: 'portal-song-usage',
  templateUrl: './song-usage.component.html',
  imports: [DatePipe, MatButton, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SongUsageComponent {
  readonly songs = input.required<SongUsage[]>()

  readonly expanded = signal(false)
  readonly bars = computed(() => getUsageBars(this.songs()))
  readonly visibleBars = computed(() => (this.expanded() ? this.bars() : this.bars().slice(0, MAX_BARS)))
  readonly forgotten = computed(() => getForgotten(this.songs()).slice(0, MAX_FORGOTTEN))
}
