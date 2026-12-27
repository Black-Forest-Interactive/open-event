import { ChangeDetectionStrategy, Component, computed, inject, input, resource, signal, WritableResource } from '@angular/core'
import { MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteService } from '@open-event/admin'
import { AccountInfo, Group, PermissionSetAccount } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { AccountSelectComponent } from '../../account/account-select/account-select.component'
import { GroupSelectComponent } from '../group-select/group-select.component'
import { getErrorKey } from '../site-error'

@Component({
  selector: 'admin-site-permission-assignment',
  templateUrl: './site-permission-assignment.component.html',
  imports: [MatIconButton, MatIcon, TranslatePipe, AccountSelectComponent, GroupSelectComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SitePermissionAssignmentComponent {
  private service = inject(SiteService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly siteId = input.required<number>()
  readonly permissionSetId = input.required<number>()

  private params = computed(() => ({ siteId: this.siteId(), id: this.permissionSetId() }))
  private accountResource = resource({
    params: this.params,
    loader: (p) => toPromise(this.service.getAccounts(p.params.siteId, p.params.id), p.abortSignal)
  })
  private groupResource = resource({
    params: this.params,
    loader: (p) => toPromise(this.service.getGroups(p.params.siteId, p.params.id), p.abortSignal)
  })

  readonly processing = signal(false)
  readonly accountInput = signal([0])
  readonly groupInput = signal([0])
  readonly failed = computed(() => !!this.accountResource.error() || !!this.groupResource.error())
  readonly accounts = computed(() => (this.accountResource.hasValue() ? this.accountResource.value() : undefined))
  readonly groups = computed(() => (this.groupResource.hasValue() ? this.groupResource.value() : undefined))

  getName(account: AccountInfo): string {
    return `${account.firstName} ${account.lastName}`.trim() || account.name
  }

  getGroupNames(entry: PermissionSetAccount): string {
    return entry.groups.map((g) => g.title).join(', ')
  }

  assignAccount(id: number) {
    this.accountInput.update(([key]) => [key + 1])
    this.execute(this.service.assignAccount(this.siteId(), this.permissionSetId(), id), this.accountResource)
  }

  revokeAccount(id: number) {
    this.execute(this.service.revokeAccount(this.siteId(), this.permissionSetId(), id), this.accountResource)
  }

  assignGroup(id: number) {
    this.groupInput.update(([key]) => [key + 1])
    this.execute(this.service.assignGroup(this.siteId(), this.permissionSetId(), id), this.groupResource, true)
  }

  revokeGroup(id: number) {
    this.execute(this.service.revokeGroup(this.siteId(), this.permissionSetId(), id), this.groupResource, true)
  }

  private execute<T extends PermissionSetAccount[] | Group[]>(request: Observable<T>, target: WritableResource<T | undefined>, reloadAccounts = false) {
    if (this.processing()) return
    this.processing.set(true)
    request.subscribe({
      next: (result) => {
        this.processing.set(false)
        target.set(result)
        if (reloadAccounts) this.accountResource.reload()
      },
      error: (error) => {
        this.processing.set(false)
        this.toast.error(this.translate.instant(getErrorKey(error, 'site.permission.message.assignFailed')))
        this.accountResource.reload()
        this.groupResource.reload()
      }
    })
  }
}
