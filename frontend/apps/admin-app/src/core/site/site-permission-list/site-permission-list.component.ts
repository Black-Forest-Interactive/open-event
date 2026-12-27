import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { SiteService } from '@open-event/admin'
import { PermissionSet } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { SitePermissionSetComponent } from '../site-permission-set/site-permission-set.component'

@Component({
  selector: 'admin-site-permission-list',
  templateUrl: './site-permission-list.component.html',
  imports: [MatButton, MatIcon, TranslatePipe, SitePermissionSetComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SitePermissionListComponent {
  private service = inject(SiteService)

  readonly siteId = input.required<number>()

  private dataResource = resource({
    params: this.siteId,
    loader: (p) => toPromise(this.service.getPermissionSets(p.params), p.abortSignal)
  })
  private roleResource = resource({ loader: (p) => toPromise(this.service.getRoles(), p.abortSignal) })

  readonly loading = this.dataResource.isLoading
  readonly failed = computed(() => !!this.dataResource.error() || !!this.roleResource.error())
  readonly entries = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : []))
  readonly roles = computed(() => (this.roleResource.hasValue() ? this.roleResource.value() : []))
  readonly opened = linkedSignal<number, number | 'new' | undefined>({ source: this.siteId, computation: () => undefined })

  toggle(id: number) {
    this.opened.update((value) => (value === id ? undefined : id))
  }

  handleSaved(permissionSet: PermissionSet) {
    const entries = this.entries()
    const known = entries.some((e) => e.id === permissionSet.id)
    this.dataResource.set(known ? entries.map((e) => (e.id === permissionSet.id ? permissionSet : e)) : [...entries, permissionSet])
    this.opened.set(permissionSet.id)
  }

  handleDeleted(permissionSet: PermissionSet) {
    this.dataResource.set(this.entries().filter((e) => e.id !== permissionSet.id))
    this.opened.set(undefined)
  }

  retry() {
    this.dataResource.reload()
    this.roleResource.reload()
  }
}
