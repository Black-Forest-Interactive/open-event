import { ChangeDetectionStrategy, Component, computed, inject, input, resource } from '@angular/core'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { GroupService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'

@Component({
  selector: 'portal-group-channels',
  templateUrl: './group-channels.component.html',
  imports: [MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupChannelsComponent {
  private service = inject(GroupService)

  groupId = input.required<number>()

  private channelResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getChannels(p.params), p.abortSignal)
  })

  readonly channels = computed(() => (this.channelResource.hasValue() ? this.channelResource.value() : []))
  readonly loading = this.channelResource.isLoading
}
