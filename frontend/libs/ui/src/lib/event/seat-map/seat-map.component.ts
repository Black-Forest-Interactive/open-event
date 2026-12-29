import { Component, computed, input, linkedSignal, output } from '@angular/core'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { EventPlaceInfo } from '@open-event/core'
import { getSeatedBlocks, getSeatRows, isSelectable, SEAT_MARKS, SeatMark, SeatOwner, SeatRow } from './seat-map.model'

const ICONS: Partial<Record<SeatMark, string>> = { mine: 'check', reserved: 'bookmark', usher: 'badge', wheelchair: 'accessible' }

const COLORS: Record<SeatMark, string> = {
  free: 'border-outline bg-surface-container-lowest',
  wheelchair: 'border-tertiary bg-surface-container-lowest text-tertiary',
  mine: 'border-on-surface bg-on-surface text-surface-container-lowest',
  taken: 'border-transparent bg-surface-container-highest',
  reserved: 'border-secondary bg-secondary-container text-on-secondary-container',
  usher: 'border-on-notice bg-notice text-on-notice',
  blocked: 'border-dashed border-outline bg-surface-container'
}

@Component({
  selector: 'lib-seat-map',
  templateUrl: './seat-map.component.html',
  imports: [MatIcon, TranslatePipe]
})
export class SeatMapComponent {
  readonly info = input.required<EventPlaceInfo>()
  readonly selected = input<number[]>([])

  readonly owners = input<Map<number, SeatOwner>>(new Map())
  readonly rowsSelectable = input(false)

  readonly toggled = output<number>()
  readonly rowToggled = output<number[]>()

  readonly icons = ICONS
  readonly colors = COLORS
  readonly isSelectable = isSelectable
  readonly blocks = computed(() => getSeatedBlocks(this.info()))
  readonly blockId = linkedSignal<number[], number | undefined>({
    source: computed(() => this.blocks().map((b) => b.id)),
    computation: (ids, previous) => (previous?.value && ids.includes(previous.value) ? previous.value : ids[0])
  })
  readonly rows = computed(() => {
    const block = this.blocks().find((b) => b.id === this.blockId())
    return block ? getSeatRows(this.info(), block, this.selected()) : []
  })
  readonly legend = computed(() => {
    const marks = new Set(this.blocks().flatMap((b) => getSeatRows(this.info(), b, this.selected()).flatMap((r) => r.seats.map((s) => s.mark))))
    return SEAT_MARKS.filter((m) => m === 'free' || (m === 'mine' && !this.rowsSelectable()) || m === 'taken' || marks.has(m))
  })

  toggleRow(row: SeatRow) {
    this.rowToggled.emit(row.seats.filter((s) => s.mark === 'free').map((s) => s.id))
  }
}
