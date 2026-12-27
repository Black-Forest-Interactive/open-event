import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { SiteService } from '@open-event/admin'
import { Room } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { SiteRoomComponent } from '../site-room/site-room.component'

@Component({
  selector: 'admin-site-room-list',
  templateUrl: './site-room-list.component.html',
  imports: [MatButton, MatIcon, TranslatePipe, SiteRoomComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteRoomListComponent {
  private service = inject(SiteService)

  readonly siteId = input.required<number>()
  readonly initialRoom = input<number>()

  private dataResource = resource({
    params: this.siteId,
    loader: (p) => toPromise(this.service.getRooms(p.params), p.abortSignal)
  })

  readonly loading = this.dataResource.isLoading
  readonly failed = computed(() => !!this.dataResource.error())
  readonly entries = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : []))
  readonly opened = linkedSignal<number, number | 'new' | undefined>({ source: this.siteId, computation: () => this.initialRoom() })

  toggle(id: number) {
    this.opened.update((value) => (value === id ? undefined : id))
  }

  getFloorKey(floor: number): string {
    if (floor === 0) return 'site.room.floor.ground'
    return floor > 0 ? 'site.room.floor.upper' : 'site.room.floor.basement'
  }

  getFloorLevel(room: Room): number {
    return Math.abs(room.floor ?? 0)
  }

  handleChanged() {
    this.opened.set(undefined)
    this.reload()
  }

  reload() {
    this.dataResource.reload()
  }
}
