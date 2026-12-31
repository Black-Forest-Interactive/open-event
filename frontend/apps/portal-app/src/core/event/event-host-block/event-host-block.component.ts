import { Component, computed, inject, input, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { RouterLink } from '@angular/router'
import { EventContact, EventInfo } from '@open-event/core'
import { AccountDisplayNamePipe, AvatarComponent } from '@open-event/ui'
import { GroupService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { MatIcon } from '@angular/material/icon'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'
import { getGroupScope } from '../../group/group-scope.util'
import { EventHostSelectComponent } from '../event-host-select/event-host-select.component'

@Component({
  selector: 'portal-event-host-block',
  templateUrl: './event-host-block.component.html',
  imports: [AvatarComponent, AccountDisplayNamePipe, TranslatePipe, MatIcon, RouterLink, EventHostSelectComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventHostBlockComponent {
  private groupService = inject(GroupService)
  private dashboardService = inject(DashboardService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  info = input.required<EventInfo>()
  contact = input<EventContact>()

  readonly saving = signal(false)
  private eventId = computed(() => (this.dashboardService.isModuleActive('group') ? this.info().event.id : undefined))
  private hostResource = resource({
    params: this.eventId,
    loader: (p) => toPromise(this.groupService.getEventHost(p.params), p.abortSignal)
  })
  readonly host = computed(() => (this.hostResource.hasValue() ? this.hostResource.value()?.host : undefined) ?? undefined)
  readonly hostLink = computed(() => {
    const host = this.host()
    return host?.readable ? `/${getGroupScope(host.type)}/details/${host.id}` : undefined
  })
  readonly canChange = computed(() => this.info().canEdit && this.info().event.status !== 'ENDED' && this.info().event.status !== 'CANCELED' && !!this.eventId())

  readonly owner = computed(() => this.info().event.owner)
  readonly phone = computed(() => this.contact()?.phone ?? '')
  readonly mobile = computed(() => this.contact()?.mobile ?? '')

  changeHost(groupId: number | null) {
    if (this.saving()) return
    const eventId = this.info().event.id
    this.saving.set(true)
    const request = groupId ? this.groupService.setEventHost(eventId, groupId) : this.groupService.clearEventHost(eventId)
    request.subscribe({
      next: (value) => {
        this.saving.set(false)
        this.hostResource.set(value)
        this.translate.get('event.host.saved').subscribe((msg) => this.toast.success(msg))
      },
      error: () => {
        this.saving.set(false)
        this.hostResource.reload()
        this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
      }
    })
  }
}
