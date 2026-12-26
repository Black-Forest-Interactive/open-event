import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { ResponsibilityService } from '@open-event/admin'
import { Responsibility, ResponsibilityChangeRequest } from '@open-event/core'
import { ConfirmDialogComponent, Page, toPromise } from '@open-event/shared'
import { BoardComponent, BoardToolbarActions } from '../../shared/board/board.component'

@Component({
  selector: 'admin-responsibility',
  templateUrl: './responsibility.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatPaginator, TranslatePipe, BoardComponent, BoardToolbarActions],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ResponsibilityComponent {
  private service = inject(ResponsibilityService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder).nonNullable

  readonly fg = this.fb.group({ name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]] })

  readonly editing = signal(false)
  readonly selectedId = signal<number | undefined>(undefined)
  readonly processing = signal(false)
  readonly pageIndex = signal(0)
  readonly pageSize = signal(25)

  private criteria = computed(() => ({ page: this.pageIndex(), size: this.pageSize() }))
  private dataResource = resource({
    params: this.criteria,
    loader: (p) => toPromise(this.service.getResponsibilities(p.params.page, p.params.size), p.abortSignal)
  })
  private result = linkedSignal<Page<Responsibility> | undefined, Page<Responsibility> | undefined>({
    source: () => (this.dataResource.hasValue() ? this.dataResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value
  })

  readonly reloading = this.dataResource.isLoading
  readonly error = this.dataResource.error
  readonly entries = computed(() => this.result()?.content ?? [])
  readonly totalSize = computed(() => this.result()?.totalSize ?? 0)

  reload() {
    this.dataResource.reload()
  }

  handlePageChange(event: PageEvent) {
    this.pageIndex.set(event.pageIndex)
    this.pageSize.set(event.pageSize)
  }

  create() {
    this.fg.reset()
    this.selectedId.set(undefined)
    this.editing.set(true)
  }

  edit(entry: Responsibility) {
    this.fg.reset({ name: entry.name })
    this.selectedId.set(entry.id)
    this.editing.set(true)
  }

  close() {
    this.editing.set(false)
    this.selectedId.set(undefined)
  }

  save() {
    if (this.processing()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const request = new ResponsibilityChangeRequest(this.fg.getRawValue().name.trim())
    const id = this.selectedId()
    this.processing.set(true)
    const saved$ = id ? this.service.updateResponsibility(id, request) : this.service.createResponsibility(request)
    saved$.subscribe({
      next: () => this.finish('responsibility.message.saved'),
      error: () => this.fail('responsibility.message.saveFailed')
    })
  }

  delete(entry: Responsibility) {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'responsibility.dialog.delete.title', text: 'responsibility.dialog.delete.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return
        this.processing.set(true)
        this.service.deleteResponsibility(entry.id).subscribe({
          next: () => this.finish('responsibility.message.deleted'),
          error: () => this.fail('responsibility.message.deleteFailed')
        })
      })
  }

  private finish(key: string) {
    this.processing.set(false)
    this.translate.get(key).subscribe((msg) => this.toast.success(msg))
    this.close()
    this.reload()
  }

  private fail(key: string) {
    this.processing.set(false)
    this.translate.get(key).subscribe((msg) => this.toast.error(msg))
  }
}
