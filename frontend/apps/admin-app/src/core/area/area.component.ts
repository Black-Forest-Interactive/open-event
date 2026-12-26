import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AreaService } from '@open-event/admin'
import { Area, AreaChangeRequest } from '@open-event/core'
import { ConfirmDialogComponent, Page, toPromise } from '@open-event/shared'
import { AreaMapComponent } from '@open-event/ui'
import { BoardComponent, BoardToolbarActions } from '../../shared/board/board.component'

@Component({
  selector: 'admin-area',
  templateUrl: './area.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatPaginator, TranslatePipe, BoardComponent, BoardToolbarActions, AreaMapComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AreaComponent {
  private service = inject(AreaService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder).nonNullable

  readonly fg = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    radius: [1000, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
    lat: new FormControl<number | null>(null, [Validators.required, Validators.min(-90), Validators.max(90)]),
    lon: new FormControl<number | null>(null, [Validators.required, Validators.min(-180), Validators.max(180)])
  })

  readonly editing = signal(false)
  readonly selectedId = signal<number | undefined>(undefined)
  readonly processing = signal(false)
  readonly pageIndex = signal(0)
  readonly pageSize = signal(25)

  private criteria = computed(() => ({ page: this.pageIndex(), size: this.pageSize() }))
  private dataResource = resource({
    params: this.criteria,
    loader: (p) => toPromise(this.service.getAreas(p.params.page, p.params.size), p.abortSignal)
  })
  private result = linkedSignal<Page<Area> | undefined, Page<Area> | undefined>({
    source: () => (this.dataResource.hasValue() ? this.dataResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value
  })

  readonly reloading = this.dataResource.isLoading
  readonly error = this.dataResource.error
  readonly entries = computed(() => this.result()?.content ?? [])
  readonly totalSize = computed(() => this.result()?.totalSize ?? 0)

  private formValue = toSignal(this.fg.valueChanges, { initialValue: this.fg.getRawValue() })
  readonly mapAreas = computed<Area[]>(() => {
    if (!this.editing()) return this.entries()
    const { name, radius, lat, lon } = this.formValue()
    if (typeof lat !== 'number' || typeof lon !== 'number' || Math.abs(lat) > 90 || Math.abs(lon) > 180 || !radius || radius < 1) return []
    return [{ id: this.selectedId() ?? 0, name: name ?? '', lat, lon, radius }]
  })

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

  edit(entry: Area) {
    this.fg.reset({ name: entry.name, radius: entry.radius, lat: entry.lat, lon: entry.lon })
    this.selectedId.set(entry.id)
    this.editing.set(true)
  }

  close() {
    this.editing.set(false)
    this.selectedId.set(undefined)
  }

  pick(id: number) {
    const entry = this.entries().find((e) => e.id === id)
    if (entry && !this.editing()) this.edit(entry)
  }

  place(position: { lat: number; lon: number }) {
    this.fg.patchValue({ lat: round(position.lat), lon: round(position.lon) })
  }

  save() {
    if (this.processing()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const value = this.fg.getRawValue()
    const request = new AreaChangeRequest(value.name.trim(), value.lat ?? 0, value.lon ?? 0, value.radius)
    const id = this.selectedId()
    this.processing.set(true)
    const saved$ = id ? this.service.updateArea(id, request) : this.service.createArea(request)
    saved$.subscribe({
      next: () => this.finish('area.message.saved'),
      error: () => this.fail('area.message.saveFailed')
    })
  }

  delete(entry: Area) {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'area.dialog.delete.title', text: 'area.dialog.delete.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return
        this.processing.set(true)
        this.service.deleteArea(entry.id).subscribe({
          next: () => this.finish('area.message.deleted'),
          error: () => this.fail('area.message.deleteFailed')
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

function round(value: number): number {
  return Math.round(value * 1e5) / 1e5
}
