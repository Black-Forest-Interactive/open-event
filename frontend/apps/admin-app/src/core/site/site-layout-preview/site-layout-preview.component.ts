import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core'
import { MatButtonToggleModule } from '@angular/material/button-toggle'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { VENUE_LAYOUT_SEAT_TYPES, VenueLayoutSeatChangeRequest, VenueLayoutSeatType } from '@open-event/core'
import { SEAT_COLORS, SEAT_ICONS } from '../site-layout/site-layout-seat'
import { getCapacity, getRows, LayoutDraftBlock, setSeatType } from '../site-layout/site-layout.model'

@Component({
  selector: 'admin-site-layout-preview',
  templateUrl: './site-layout-preview.component.html',
  imports: [MatButtonToggleModule, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteLayoutPreviewComponent {
  readonly blocks = input.required<LayoutDraftBlock[]>()

  readonly changed = output<LayoutDraftBlock>()

  readonly types = VENUE_LAYOUT_SEAT_TYPES
  readonly type = signal<VenueLayoutSeatType>('BOOKABLE')
  readonly entries = computed(() =>
    this.blocks()
      .filter((b) => b.type !== 'STAGE')
      .map((block) => ({ block, rows: getRows(block), capacity: getCapacity([block]) }))
  )
  readonly icons = SEAT_ICONS
  readonly colors = SEAT_COLORS

  mark(block: LayoutDraftBlock, seat: VenueLayoutSeatChangeRequest) {
    if (seat.type !== this.type()) this.changed.emit(setSeatType(block, seat, this.type()))
  }
}
