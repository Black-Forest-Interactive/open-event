import { ChangeDetectionStrategy, Component, computed, inject, input, resource, signal } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteService } from '@open-event/admin'
import { Group, VenueAccess } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { GroupSelectComponent } from '../group-select/group-select.component'
import { getErrorKey } from '../site-error'

@Component({
  selector: 'admin-site-room-group',
  templateUrl: './site-room-group.component.html',
  imports: [MatButton, MatIconButton, MatIcon, TranslatePipe, GroupSelectComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteRoomGroupComponent {
  private service = inject(SiteService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly siteId = input.required<number>()
  readonly roomId = input.required<number>()
  readonly scope = input<'room' | 'venue'>('room')

  private params = computed(() => ({ siteId: this.siteId(), id: this.roomId(), venue: this.scope() === 'venue' }))
  private dataResource = resource({
    params: this.params,
    loader: (p) =>
      toPromise<Group[] | VenueAccess>(p.params.venue ? this.service.getVenueGroups(p.params.siteId, p.params.id) : this.service.getRoomGroups(p.params.siteId, p.params.id), p.abortSignal)
  })

  readonly processing = signal(false)
  readonly groupInput = signal([0])
  readonly failed = computed(() => !!this.dataResource.error())
  private access = computed(() => {
    const value = this.dataResource.hasValue() ? this.dataResource.value() : undefined
    return Array.isArray(value) ? { groups: value, locked: false } : value
  })
  readonly groups = computed(() => this.access()?.groups)
  readonly locked = computed(() => this.access()?.locked ?? false)

  assign(id: number) {
    this.groupInput.update(([key]) => [key + 1])
    const { siteId, id: roomId, venue } = this.params()
    this.execute(venue ? this.service.assignVenueGroup(siteId, roomId, id) : this.service.assignRoomGroup(siteId, roomId, id))
  }

  revoke(id: number) {
    const { siteId, id: roomId, venue } = this.params()
    this.execute(venue ? this.service.revokeVenueGroup(siteId, roomId, id) : this.service.revokeRoomGroup(siteId, roomId, id))
  }

  open() {
    this.execute(this.service.openVenue(this.siteId(), this.roomId()))
  }

  private execute(request: Observable<Group[] | VenueAccess>) {
    if (this.processing()) return
    this.processing.set(true)
    request.subscribe({
      next: (result) => {
        this.processing.set(false)
        this.dataResource.set(result)
      },
      error: (error) => {
        this.processing.set(false)
        this.toast.error(this.translate.instant(getErrorKey(error, `site.${this.scope()}.group.message.assignFailed`)))
        this.dataResource.reload()
      }
    })
  }
}
