import { ChangeDetectionStrategy, Component, computed, inject, input, output, resource, signal } from '@angular/core'
import { RouterLink } from '@angular/router'
import { MatFormField, MatHint, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatOption, MatSelect } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AddressService, GroupInfo, GroupMemberInfo, GroupService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe } from '@open-event/ui'

const MAX_ADDRESSES = 100

@Component({
  selector: 'portal-group-meeting-places',
  templateUrl: './group-meeting-places.component.html',
  imports: [RouterLink, MatFormField, MatHint, MatLabel, MatIcon, MatOption, MatSelect, TranslatePipe, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupMeetingPlacesComponent {
  private service = inject(GroupService)
  private addressService = inject(AddressService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  info = input.required<GroupInfo>()
  members = input.required<GroupMemberInfo[]>()
  changed = output<void>()

  readonly saving = signal(false)

  private addressResource = resource({ loader: (p) => toPromise(this.addressService.getAddresses(0, MAX_ADDRESSES), p.abortSignal) })

  readonly addresses = computed(() => (this.addressResource.hasValue() ? this.addressResource.value().content : []))
  readonly loading = this.addressResource.isLoading
  readonly selectedId = computed(() => this.info().membership?.addressId ?? 0)
  readonly places = computed(() => this.members().flatMap((m) => (m.meetingPlace ? [{ id: m.id, account: m.account, address: m.meetingPlace }] : [])))

  select(addressId: number) {
    const id = this.info().group.id
    this.saving.set(true)
    const saved$ = addressId ? this.service.setMeetingPlace(id, addressId) : this.service.clearMeetingPlace(id)
    saved$.subscribe({
      next: () => this.finish(true),
      error: () => this.finish(false)
    })
  }

  private finish(success: boolean) {
    this.saving.set(false)
    this.translate.get(success ? 'group.message.meetingPlaceSaved' : 'action.error').subscribe((msg) => (success ? this.toast.success(msg) : this.toast.error(msg)))
    this.changed.emit()
  }
}
