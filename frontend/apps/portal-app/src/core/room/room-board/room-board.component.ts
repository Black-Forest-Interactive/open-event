import { ChangeDetectionStrategy, Component, computed, inject, resource } from '@angular/core'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { RoomInfo, RoomService } from '@open-event/portal'
import { LoadingBarComponent, restoreScrollOnBack, toPromise } from '@open-event/shared'
import { RoomFactsComponent } from '../room-facts/room-facts.component'
import { getRoomIcon } from '../room-icon.util'

interface SiteRooms {
  id: number
  name: string
  rooms: RoomInfo[]
}

@Component({
  selector: 'portal-room-board',
  templateUrl: './room-board.component.html',
  imports: [RouterLink, MatButton, MatIcon, TranslatePipe, LoadingBarComponent, RoomFactsComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomBoardComponent {
  private service = inject(RoomService)

  private roomResource = resource({
    loader: (p) => toPromise(this.service.getRooms(), p.abortSignal)
  })

  readonly getRoomIcon = getRoomIcon
  private requestResource = resource({
    params: () => this.canManage() || undefined,
    loader: (p) => toPromise(this.service.getRequests(), p.abortSignal)
  })

  readonly reloading = this.roomResource.isLoading
  readonly failed = computed(() => !!this.roomResource.error())
  readonly rooms = computed(() => (this.roomResource.hasValue() ? this.roomResource.value() : []))
  readonly canManage = computed(() => this.rooms().some((room) => room.canManage))
  readonly requestCount = computed(() => (this.requestResource.hasValue() ? this.requestResource.value().length : 0))
  readonly sites = computed<SiteRooms[]>(() => {
    const sites = new Map<number, SiteRooms>()
    this.rooms().forEach((room) => {
      const site = sites.get(room.siteId) ?? { id: room.siteId, name: room.siteName, rooms: [] }
      site.rooms.push(room)
      sites.set(room.siteId, site)
    })
    return [...sites.values()]
  })

  constructor() {
    restoreScrollOnBack(computed(() => this.rooms().length > 0))
  }

  reload() {
    this.roomResource.reload()
  }
}
