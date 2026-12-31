import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { TranslatePipe } from '@ngx-translate/core'
import { GroupEventInfo, GroupService } from '@open-event/portal'
import { LoadingBarComponent, Page, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, EventDateTileComponent } from '@open-event/ui'

const PAGE_SIZE = 5

@Component({
  selector: 'portal-group-events',
  templateUrl: './group-events.component.html',
  imports: [DatePipe, RouterLink, MatButton, TranslatePipe, LoadingBarComponent, AccountDisplayNamePipe, EventDateTileComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupEventsComponent {
  private service = inject(GroupService)

  groupId = input.required<number>()
  visitor = input(false)

  private size = signal(PAGE_SIZE)

  private criteria = computed(() => ({ groupId: this.groupId(), size: this.size() }))
  private eventResource = resource({
    params: this.criteria,
    loader: (p) => toPromise(this.service.getEvents(p.params.groupId, 0, p.params.size), p.abortSignal)
  })
  private page = linkedSignal<Page<GroupEventInfo> | undefined, Page<GroupEventInfo> | undefined>({
    source: () => (this.eventResource.hasValue() ? this.eventResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value
  })

  readonly events = computed(() => this.page()?.content ?? [])
  readonly hasMore = computed(() => this.events().length < (this.page()?.totalSize ?? 0))
  readonly loading = this.eventResource.isLoading
  readonly error = this.eventResource.error

  loadMore() {
    this.size.update((v) => v + PAGE_SIZE)
  }
}
