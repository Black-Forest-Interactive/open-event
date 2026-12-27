import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { RoomInfo } from '@open-event/portal'

@Component({
  selector: 'portal-room-facts',
  templateUrl: './room-facts.component.html',
  imports: [MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomFactsComponent {
  room = input.required<RoomInfo>()

  readonly floorLevel = computed(() => Math.abs(this.room().floor ?? 0))
  readonly floorKey = computed(() => {
    const floor = this.room().floor
    if (floor === null) return undefined
    if (floor === 0) return 'room.floor.ground'
    return floor > 0 ? 'room.floor.upper' : 'room.floor.basement'
  })
}
