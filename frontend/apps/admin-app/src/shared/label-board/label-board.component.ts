import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Page, toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { BoardComponent, BoardToolbarActions } from '../board/board.component'
import { ConfirmService } from '../confirm.service'

export interface Label {
  id: number
  name: string
  iconUrl: string
}

export interface LabelAPI {
  search(text: string, page: number, size: number): Observable<Page<Label>>
  create(name: string, iconUrl: string): Observable<Label>
  update(id: number, name: string, iconUrl: string): Observable<Label>
  delete(id: number): Observable<Label>
}

@Component({
  selector: 'admin-label-board',
  templateUrl: './label-board.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatPaginator, TranslatePipe, BoardComponent, BoardToolbarActions],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class LabelBoardComponent {
  private confirm = inject(ConfirmService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly prefix = input.required<string>()
  readonly api = input.required<LabelAPI>()
  readonly maxLength = input(255)

  readonly fg = inject(FormBuilder).nonNullable.group({ name: ['', [Validators.required, Validators.pattern(/\S/)]], iconUrl: [''] })
  readonly editing = signal(false)
  readonly selectedId = signal<number | undefined>(undefined)
  readonly processing = signal(false)
  readonly search = signal('')
  readonly size = signal(25)
  readonly page = linkedSignal({ source: this.search, computation: () => 0 })

  private dataResource = resource({
    params: () => ({ search: this.search(), page: this.page(), size: this.size() }),
    loader: ({ params, abortSignal }) => toPromise(this.api().search(params.search, params.page, params.size), abortSignal)
  })
  private result = linkedSignal<Page<Label> | undefined, Page<Label> | undefined>({
    source: () => (this.dataResource.hasValue() ? this.dataResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value
  })

  readonly reloading = this.dataResource.isLoading
  readonly failed = computed(() => !!this.dataResource.error())
  readonly entries = computed(() => this.result()?.content ?? [])
  readonly totalSize = computed(() => this.result()?.totalSize ?? 0)

  reload() {
    this.dataResource.reload()
  }

  handlePageChange(event: PageEvent) {
    this.page.set(event.pageIndex)
    this.size.set(event.pageSize)
  }

  create() {
    this.fg.reset()
    this.selectedId.set(undefined)
    this.editing.set(true)
  }

  edit(entry: Label) {
    this.fg.reset({ name: entry.name, iconUrl: entry.iconUrl })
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
    const { name, iconUrl } = this.fg.getRawValue()
    const id = this.selectedId()
    this.processing.set(true)
    const saved$ = id ? this.api().update(id, name.trim(), iconUrl.trim()) : this.api().create(name.trim(), iconUrl.trim())
    saved$.subscribe({
      next: () => {
        this.processing.set(false)
        this.toast.success(this.translate.instant('label.saved'))
        this.close()
        this.reload()
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('action.failed'))
      }
    })
  }

  delete(entry: Label) {
    const prefix = this.prefix()
    this.confirm
      .run({ title: `${prefix}.dialog.delete.title`, text: `${prefix}.dialog.delete.question`, details: [entry.name] }, () => this.api().delete(entry.id))
      .subscribe(() => {
        this.close()
        this.reload()
      })
  }
}
