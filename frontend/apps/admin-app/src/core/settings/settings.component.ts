import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SettingsService } from '@open-event/admin'
import { Setting, SettingChangeRequest, VALUE_TYPE_STRING, VALUE_TYPES } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { BoardComponent, BoardToolbarActions } from '../../shared/board/board.component'

@Component({
  selector: 'admin-settings',
  templateUrl: './settings.component.html',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatIcon, MatInput, MatPaginator, MatSelectModule, TranslatePipe, BoardComponent, BoardToolbarActions],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SettingsComponent {
  private service = inject(SettingsService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly types = VALUE_TYPES
  readonly fg = inject(FormBuilder).nonNullable.group({ key: ['', Validators.required], value: ['', Validators.required], type: [VALUE_TYPE_STRING, Validators.required] })
  readonly editing = signal(false)
  readonly selected = signal<Setting | undefined>(undefined)
  readonly processing = signal(false)
  readonly page = signal(0)
  readonly size = signal(25)

  private dataResource = resource({
    params: () => ({ page: this.page(), size: this.size() }),
    loader: ({ params, abortSignal }) => toPromise(this.service.getAllSetting(params.page, params.size), abortSignal)
  })
  private result = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))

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
    this.open(undefined)
  }

  edit(entry: Setting) {
    this.open(entry)
  }

  close() {
    this.editing.set(false)
    this.selected.set(undefined)
  }

  save() {
    if (this.processing()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const { key, value, type } = this.fg.getRawValue()
    const request = new SettingChangeRequest(key, value, type)
    const selected = this.selected()
    this.processing.set(true)
    const saved$ = selected ? this.service.updateSetting(selected.id, request) : this.service.createSetting(request)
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

  private open(entry: Setting | undefined) {
    this.fg.reset(entry ? { key: entry.key, value: `${entry.value}`, type: entry.type } : undefined)
    const { key, type } = this.fg.controls
    for (const control of [key, type]) {
      if (entry) control.disable()
      else control.enable()
    }
    this.selected.set(entry)
    this.editing.set(true)
  }
}
