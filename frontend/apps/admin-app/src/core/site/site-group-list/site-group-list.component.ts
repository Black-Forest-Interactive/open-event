import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatSlideToggle, MatSlideToggleChange } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { GroupSearchEntry, SiteService } from '@open-event/admin'
import { SiteGroup } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { GroupSelectComponent } from '../group-select/group-select.component'
import { getErrorKey } from '../site-error'

interface Confirmation {
  type: 'move' | 'remove'
  group: GroupSearchEntry
  site: string
}

@Component({
  selector: 'admin-site-group-list',
  templateUrl: './site-group-list.component.html',
  imports: [MatButton, MatIconButton, MatIcon, MatSlideToggle, TranslatePipe, GroupSelectComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteGroupListComponent {
  private service = inject(SiteService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly siteId = input.required<number>()
  readonly archived = input(false)

  private dataResource = resource({
    params: this.siteId,
    loader: (p) => toPromise(this.service.getSiteGroups(p.params), p.abortSignal)
  })

  readonly processing = signal(false)
  readonly groupInput = signal([0])
  readonly confirming = linkedSignal<number, Confirmation | undefined>({ source: this.siteId, computation: () => undefined })
  readonly failed = computed(() => !!this.dataResource.error())
  readonly entries = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))

  select(group: GroupSearchEntry) {
    this.groupInput.update(([key]) => [key + 1])
    this.confirming.set(undefined)
    if (this.processing() || this.entries()?.some((entry) => entry.group.id === Number(group.id))) return
    const siteId = this.siteId()
    if (!group.siteId || group.siteId === siteId) return this.assign(group)
    this.processing.set(true)
    this.service.getSite(group.siteId).subscribe({
      next: (site) => {
        this.processing.set(false)
        if (siteId === this.siteId()) this.confirming.set({ type: 'move', group, site: site.name })
      },
      error: () => this.fail('site.group.message.assignFailed')
    })
  }

  confirm({ type, group }: Confirmation) {
    this.confirming.set(undefined)
    if (type === 'move') this.assign(group)
    else this.execute(this.service.revokeSiteGroup(this.siteId(), group.id))
  }

  toggle(entry: SiteGroup, event: MatSlideToggleChange) {
    if (this.processing()) return
    this.execute(this.service.assignSiteGroup(this.siteId(), entry.group.id, event.checked), () => (event.source.checked = entry.visibleForAll))
  }

  private assign(group: GroupSearchEntry) {
    this.execute(this.service.assignSiteGroup(this.siteId(), group.id, false))
  }

  private execute(request: Observable<SiteGroup[]>, undo?: () => void) {
    if (this.processing()) return
    const siteId = this.siteId()
    this.processing.set(true)
    request.subscribe({
      next: (result) => {
        this.processing.set(false)
        if (siteId === this.siteId()) this.dataResource.set(result)
      },
      error: (error) => {
        undo?.()
        this.fail(getErrorKey(error, 'site.group.message.assignFailed'))
      }
    })
  }

  private fail(key: string) {
    this.processing.set(false)
    this.toast.error(this.translate.instant(key))
    this.dataResource.reload()
  }
}
