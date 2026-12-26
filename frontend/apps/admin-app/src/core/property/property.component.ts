import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { AbstractControl, FormBuilder, FormControl, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { PropertyService } from '@open-event/admin'
import { Property, PROPERTY_TYPES, PropertyChangeRequest, PropertyType } from '@open-event/core'
import { ConfirmDialogComponent, Page, toPromise } from '@open-event/shared'
import { BoardComponent, BoardToolbarActions } from '../../shared/board/board.component'

@Component({
  selector: 'admin-property',
  templateUrl: './property.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatPaginator, TranslatePipe, BoardComponent, BoardToolbarActions, MatSelectModule],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class PropertyComponent {
  private service = inject(PropertyService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder).nonNullable

  readonly types = PROPERTY_TYPES
  readonly fg = this.fb.group(
    {
      name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
      type: this.fb.control<PropertyType>('NUMBER'),
      minValue: new FormControl<number | null>(1, Validators.pattern(/^-?\d+$/)),
      maxValue: new FormControl<number | null>(5, Validators.pattern(/^-?\d+$/)),
      description: ['', Validators.maxLength(500)]
    },
    { validators: minBelowMax }
  )

  readonly editing = signal(false)
  readonly selectedId = signal<number | undefined>(undefined)
  readonly processing = signal(false)
  readonly pageIndex = signal(0)
  readonly pageSize = signal(25)

  private criteria = computed(() => ({ page: this.pageIndex(), size: this.pageSize() }))
  private dataResource = resource({
    params: this.criteria,
    loader: (p) => toPromise(this.service.getProperties(p.params.page, p.params.size), p.abortSignal)
  })
  private result = linkedSignal<Page<Property> | undefined, Page<Property> | undefined>({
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

  edit(entry: Property) {
    this.fg.reset({ name: entry.name, type: entry.type, minValue: entry.minValue ?? null, maxValue: entry.maxValue ?? null, description: entry.description })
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
    const value = this.fg.getRawValue()
    const request = new PropertyChangeRequest(
      value.name.trim(),
      value.type,
      value.type === 'NUMBER' ? (value.minValue ?? undefined) : undefined,
      value.type === 'NUMBER' ? (value.maxValue ?? undefined) : undefined,
      value.description.trim()
    )
    const id = this.selectedId()
    this.processing.set(true)
    const saved$ = id ? this.service.updateProperty(id, request) : this.service.createProperty(request)
    saved$.subscribe({
      next: () => this.finish('property.message.saved'),
      error: () => this.fail('property.message.saveFailed')
    })
  }

  delete(entry: Property) {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'property.dialog.delete.title', text: 'property.dialog.delete.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return
        this.processing.set(true)
        this.service.deleteProperty(entry.id).subscribe({
          next: () => this.finish('property.message.deleted'),
          error: () => this.fail('property.message.deleteFailed')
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

function minBelowMax(control: AbstractControl): ValidationErrors | null {
  const { type, minValue, maxValue } = control.value
  return type === 'NUMBER' && typeof minValue === 'number' && typeof maxValue === 'number' && minValue > maxValue ? { range: true } : null
}
