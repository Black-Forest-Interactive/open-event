import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal, viewChild } from '@angular/core'
import { NgTemplateOutlet } from '@angular/common'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { MatSelectModule } from '@angular/material/select'
import { MatTab, MatTabGroup } from '@angular/material/tabs'
import { ActivatedRoute } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteService } from '@open-event/admin'
import { AddressChangeRequest, Site, SITE_STATUS, SiteChangeRequest, SiteStatus } from '@open-event/core'
import { Page, toPromise } from '@open-event/shared'
import { AddressChangeComponent } from '@open-event/ui'
import { BoardComponent, BoardToolbarActions } from '../../shared/board/board.component'
import { getErrorKey } from './site-error'
import { SiteGroupListComponent } from './site-group-list/site-group-list.component'
import { SitePermissionListComponent } from './site-permission-list/site-permission-list.component'
import { SiteRoomListComponent } from './site-room-list/site-room-list.component'
import { SiteVisitCodeComponent } from './site-visit-code/site-visit-code.component'

@Component({
  selector: 'admin-site',
  templateUrl: './site.component.html',
  imports: [
    NgTemplateOutlet,
    ReactiveFormsModule,
    MatButton,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    MatPaginator,
    MatSelectModule,
    MatTab,
    MatTabGroup,
    TranslatePipe,
    BoardComponent,
    BoardToolbarActions,
    AddressChangeComponent,
    SiteGroupListComponent,
    SitePermissionListComponent,
    SiteRoomListComponent,
    SiteVisitCodeComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteComponent {
  private service = inject(SiteService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder).nonNullable
  private addressForm = viewChild(AddressChangeComponent)

  private query = inject(ActivatedRoute).snapshot.queryParamMap

  readonly returned = { site: Number(this.query.get('site')), room: Number(this.query.get('room')) }
  readonly statuses = SITE_STATUS
  readonly fg = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    description: [''],
    status: ['ACTIVE' as SiteStatus],
    imageUrl: ['', Validators.maxLength(255)]
  })

  readonly editing = signal(false)
  readonly selected = signal<Site | undefined>(undefined)
  readonly confirming = signal(false)
  readonly processing = signal(false)
  readonly tab = signal(this.returned.room ? 1 : 0)
  readonly pageIndex = signal(0)
  readonly pageSize = signal(25)

  private criteria = computed(() => ({ page: this.pageIndex(), size: this.pageSize() }))
  private dataResource = resource({
    params: this.criteria,
    loader: (p) => toPromise(this.service.getSites(p.params.page, p.params.size), p.abortSignal)
  })
  private result = linkedSignal<Page<Site> | undefined, Page<Site> | undefined>({
    source: () => (this.dataResource.hasValue() ? this.dataResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value
  })
  private selectedId = computed(() => this.selected()?.id)
  private addressResource = resource({
    params: this.selectedId,
    loader: (p) => toPromise(this.service.getSiteAddress(p.params), p.abortSignal)
  })

  readonly reloading = this.dataResource.isLoading
  readonly error = this.dataResource.error
  readonly entries = computed(() => this.result()?.content ?? [])
  readonly totalSize = computed(() => this.result()?.totalSize ?? 0)
  readonly address = computed(() => (this.addressResource.hasValue() ? this.addressResource.value() : undefined))
  readonly addressError = this.addressResource.error

  constructor() {
    if (this.returned.site)
      this.service.getSite(this.returned.site).subscribe({ next: (site) => !this.editing() && this.edit(site), error: () => this.toast.error(this.translate.instant('site.message.loadFailed')) })
  }

  reload() {
    this.dataResource.reload()
    if (this.addressError()) this.addressResource.reload()
  }

  getLabel(key: string, count: number | undefined): string {
    const label = this.translate.instant(key)
    return count === undefined ? label : `${label} (${count})`
  }

  handlePageChange(event: PageEvent) {
    this.pageIndex.set(event.pageIndex)
    this.pageSize.set(event.pageSize)
  }

  create() {
    this.fg.reset()
    this.selected.set(undefined)
    this.confirming.set(false)
    this.editing.set(true)
  }

  edit(entry: Site) {
    this.fg.reset({ name: entry.name, description: entry.description, status: entry.status, imageUrl: entry.imageUrl })
    this.selected.set(entry)
    this.confirming.set(false)
    this.editing.set(true)
  }

  close() {
    this.editing.set(false)
    this.selected.set(undefined)
  }

  save() {
    const address = this.addressForm()
    if (this.processing() || !address) return
    if (this.fg.invalid || address.fg.invalid) {
      this.fg.markAllAsTouched()
      address.fg.markAllAsTouched()
      return
    }
    const value = this.fg.getRawValue()
    const request = new SiteChangeRequest(value.name.trim(), value.description.trim(), value.status, value.imageUrl.trim(), address.fg.getRawValue() as AddressChangeRequest)
    const id = this.selected()?.id
    this.processing.set(true)
    const saved$ = id ? this.service.updateSite(id, request) : this.service.createSite(request)
    saved$.subscribe({
      next: (site) => {
        this.finish('site.message.saved')
        this.edit(site)
        if (id) this.addressResource.reload()
      },
      error: (error) => this.fail(getErrorKey(error, 'site.message.saveFailed'))
    })
  }

  delete(site: Site) {
    if (this.processing()) return
    this.processing.set(true)
    this.service.deleteSite(site.id).subscribe({
      next: () => {
        this.finish('site.message.deleted')
        this.close()
      },
      error: (error) => this.fail(getErrorKey(error, 'site.message.deleteFailed', 'site.message.inUse'))
    })
  }

  private finish(key: string) {
    this.processing.set(false)
    this.toast.success(this.translate.instant(key))
    this.dataResource.reload()
  }

  private fail(key: string) {
    this.processing.set(false)
    this.toast.error(this.translate.instant(key))
  }
}
