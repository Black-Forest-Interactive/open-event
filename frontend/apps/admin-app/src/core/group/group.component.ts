import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { MatSelectModule } from '@angular/material/select'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AreaService, GroupDetailInfo, GroupSearchEntry, GroupService } from '@open-event/admin'
import { Group, GROUP_STATUS, GroupChangeRequest, GroupStatus, GroupType } from '@open-event/core'
import { Page, toPromise } from '@open-event/shared'
import { BoardComponent, BoardToolbarActions } from '../../shared/board/board.component'
import { GroupMemberListComponent } from './group-member-list/group-member-list.component'

@Component({
  selector: 'admin-group',
  templateUrl: './group.component.html',
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    MatPaginator,
    MatSelectModule,
    MatSlideToggle,
    TranslatePipe,
    BoardComponent,
    BoardToolbarActions,
    GroupMemberListComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupComponent {
  private service = inject(GroupService)
  private areaService = inject(AreaService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder)

  readonly types: GroupType[] = ['HOME', 'TEAM', 'KIDS']
  readonly statuses = GROUP_STATUS
  readonly fg = this.fb.group({
    type: this.fb.nonNullable.control<GroupType>('HOME'),
    title: this.fb.nonNullable.control('', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]),
    shortText: this.fb.nonNullable.control('', Validators.maxLength(255)),
    longText: this.fb.nonNullable.control(''),
    status: this.fb.nonNullable.control<GroupStatus>('ACTIVE'),
    areaId: this.fb.control<number | null>(null, Validators.required),
    openForRequests: this.fb.nonNullable.control(true),
    maxMembers: this.fb.control<number | null>(null, [Validators.min(1), Validators.pattern(/^\d+$/)])
  })

  readonly editing = signal(false)
  readonly selectedId = signal<number | undefined>(undefined)
  readonly confirming = signal(false)
  readonly processing = signal(false)
  readonly query = signal('')
  readonly pageIndex = signal(0)
  readonly pageSize = signal(25)

  private dataResource = resource({
    params: () => ({ query: this.query(), page: this.pageIndex(), size: this.pageSize() }),
    loader: (p) => toPromise(this.service.search(p.params.query, p.params.page, p.params.size), p.abortSignal)
  })
  private result = linkedSignal<Page<GroupSearchEntry> | undefined, Page<GroupSearchEntry> | undefined>({
    source: () => (this.dataResource.hasValue() ? this.dataResource.value().result : undefined),
    computation: (value, previous) => value ?? previous?.value
  })
  private areaResource = resource({ loader: (p) => toPromise(this.areaService.getAreas(0, 1000), p.abortSignal) })

  readonly reloading = this.dataResource.isLoading
  readonly error = this.dataResource.error
  readonly entries = computed(() => this.result()?.content ?? [])
  readonly totalSize = computed(() => this.result()?.totalSize ?? 0)
  readonly areas = computed(() => (this.areaResource.hasValue() ? this.areaResource.value().content : []))
  readonly noArea = computed(() => this.areaResource.hasValue() && this.areas().length === 0)
  readonly detail = signal<GroupDetailInfo | undefined>(undefined)

  reload() {
    this.dataResource.reload()
    this.areaResource.reload()
  }

  search(value: string) {
    this.query.set(value.trim())
    this.pageIndex.set(0)
  }

  handlePageChange(event: PageEvent) {
    this.pageIndex.set(event.pageIndex)
    this.pageSize.set(event.pageSize)
  }

  isSelected(entry: GroupSearchEntry): boolean {
    return Number(entry.id) === this.selectedId()
  }

  create() {
    this.fg.reset()
    this.fg.controls.type.enable()
    this.detail.set(undefined)
    this.selectedId.set(undefined)
    this.confirming.set(false)
    this.editing.set(true)
  }

  edit(entry: GroupSearchEntry | Group) {
    const id = Number(entry.id)
    this.detail.set(undefined)
    this.selectedId.set(id)
    this.confirming.set(false)
    this.editing.set(true)
    this.service.getInfo(id).subscribe({
      next: (info) => {
        if (this.selectedId() !== id) return
        this.fg.reset(info.group)
        this.fg.controls.type.disable()
        this.detail.set(info)
      },
      error: () => {
        if (this.selectedId() !== id) return
        this.close()
        this.toast.error(this.translate.instant('group.message.loadFailed'))
      }
    })
  }

  close() {
    this.editing.set(false)
    this.selectedId.set(undefined)
    this.detail.set(undefined)
  }

  save() {
    if (this.processing()) return
    const value = this.fg.getRawValue()
    if (this.fg.invalid || !value.areaId) {
      this.fg.markAllAsTouched()
      return
    }
    const detail = this.detail()
    const request = new GroupChangeRequest(
      value.type,
      value.title.trim(),
      value.shortText.trim(),
      value.longText.trim(),
      value.status,
      value.areaId,
      detail?.categoryIds ?? [],
      detail?.audienceIds ?? [],
      detail?.properties ?? {},
      value.openForRequests,
      value.maxMembers
    )
    this.processing.set(true)
    const saved$ = detail ? this.service.updateGroup(detail.group.id, request) : this.service.createGroup(request)
    saved$.subscribe({
      next: (group) => {
        this.finish('group.message.saved')
        this.edit(group)
      },
      error: () => this.fail('group.message.saveFailed')
    })
  }

  delete(group: Group) {
    if (this.processing()) return
    this.processing.set(true)
    this.service.deleteGroup(group.id).subscribe({
      next: () => {
        this.finish('group.message.deleted')
        this.close()
      },
      error: () => this.fail('group.message.deleteFailed')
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
