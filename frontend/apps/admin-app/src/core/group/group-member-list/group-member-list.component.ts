import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatSelectChange, MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { GroupMemberEntry, GroupService } from '@open-event/admin'
import { AccountSearchEntry, MEMBER_ROLES } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { AccountSelectComponent } from '../../account/account-select/account-select.component'

@Component({
  selector: 'admin-group-member-list',
  templateUrl: './group-member-list.component.html',
  imports: [MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatSelectModule, TranslatePipe, AccountSelectComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupMemberListComponent {
  private service = inject(GroupService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly groupId = input.required<number>()
  readonly canManage = input(false)
  readonly roles = MEMBER_ROLES

  private dataResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getMembers(p.params), p.abortSignal)
  })

  readonly processing = signal(false)
  readonly accountInput = signal([0])
  readonly confirming = linkedSignal<number, GroupMemberEntry | undefined>({ source: this.groupId, computation: () => undefined })
  readonly failed = computed(() => !!this.dataResource.error())
  readonly entries = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))

  getName(entry: GroupMemberEntry): string {
    return `${entry.account.firstName} ${entry.account.lastName}`.trim() || entry.account.name
  }

  add(account: AccountSearchEntry) {
    this.accountInput.update(([key]) => [key + 1])
    const id = Number(account.id)
    if (this.entries()?.some((entry) => entry.account.id === id && entry.status === 'ACTIVE')) return
    this.execute(this.service.addMember(this.groupId(), id), 'added')
  }

  changeRole(entry: GroupMemberEntry, event: MatSelectChange) {
    this.execute(this.service.setMemberRole(this.groupId(), entry.id, event.value), 'roleSaved')
  }

  remove(entry: GroupMemberEntry) {
    this.confirming.set(undefined)
    this.execute(this.service.removeMember(this.groupId(), entry.id), 'removed')
  }

  private execute(request: Observable<unknown>, key: string) {
    if (this.processing()) return
    this.processing.set(true)
    request.subscribe({
      next: () => this.finish(() => this.toast.success(this.translate.instant('group.member.message.' + key))),
      error: () => this.finish(() => this.toast.error(this.translate.instant('group.member.message.failed')))
    })
  }

  private finish(notify: () => void) {
    this.processing.set(false)
    notify()
    this.dataResource.reload()
  }
}
