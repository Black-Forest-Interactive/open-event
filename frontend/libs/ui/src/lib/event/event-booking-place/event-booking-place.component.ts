import { Component, computed, inject, input } from '@angular/core'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { SeatMapComponent } from '../seat-map/seat-map.component'
import { countFreeSeats, PlaceMode } from '../seat-map/seat-map.model'
import { EventPlaceStore } from './event-place.store'

@Component({
  selector: 'lib-event-booking-place',
  templateUrl: './event-booking-place.component.html',
  imports: [MatIcon, TranslatePipe, SeatMapComponent]
})
export class EventBookingPlaceComponent {
  readonly store = inject(EventPlaceStore)

  readonly admission = input<string>()

  readonly icons: Record<PlaceMode, string> = { SEAT: 'event_seat', FREE: 'chair', STANDING: 'groups' }
  readonly tooFewSeats = computed(() => {
    const info = this.store.info()
    return !!info && countFreeSeats(info) < this.store.count()
  })
  readonly standing = computed(() => {
    const info = this.store.info()
    if (!info) return []
    return info.standing.map((s) => {
      const block = info.plan.blocks.find((b) => b.id === s.blockId)
      const selected = this.store.standingId() === s.blockId
      const free = Math.max(0, s.free - (selected ? this.store.count() : 0))
      return {
        ...s,
        name: block?.name ?? '',
        accessible: !!block?.accessible,
        selected,
        disabled: !selected && s.free < this.store.count(),
        left: free,
        used: s.capacity > 0 ? ((s.capacity - free) / s.capacity) * 100 : 100
      }
    })
  })
}
