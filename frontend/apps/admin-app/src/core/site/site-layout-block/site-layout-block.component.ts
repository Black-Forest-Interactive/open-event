import { ChangeDetectionStrategy, Component, computed, effect, inject, input, linkedSignal, OnInit, output, signal } from '@angular/core'
import { takeUntilDestroyed } from '@angular/core/rxjs-interop'
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe } from '@ngx-translate/core'
import { StepperInputComponent } from '@open-event/ui'
import {
  addRows,
  getNextRowLabel,
  getRowLabels,
  getRows,
  getRowSizes,
  GRID,
  hasRow,
  LayoutDraftBlock,
  MAX_ROWS,
  MAX_SEATS,
  MAX_STAGE_SIZE,
  parseRowSizes,
  removeRow,
  resizeRow,
  resizeTo,
  setRowSizes
} from '../site-layout/site-layout.model'

@Component({
  selector: 'admin-site-layout-block',
  templateUrl: './site-layout-block.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatCheckbox, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, StepperInputComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteLayoutBlockComponent implements OnInit {
  private fb = inject(FormBuilder).nonNullable

  readonly block = input.required<LayoutDraftBlock>()
  readonly validate = input(false)

  readonly changed = output<LayoutDraftBlock>()

  readonly maxRows = MAX_ROWS
  readonly maxSeats = MAX_SEATS
  readonly maxSize = MAX_STAGE_SIZE
  readonly step = GRID
  readonly fg = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    capacity: new FormControl<number | null>(null),
    accessible: [false]
  })
  readonly rows = computed(() => getRows(this.block()))
  readonly pattern = linkedSignal(() => getRowSizes(this.block()).join('-'))
  readonly patternError = linkedSignal<LayoutDraftBlock, string | undefined>({ source: this.block, computation: () => undefined })
  private nextRow = computed(() => getNextRowLabel(this.block()))
  readonly firstRow = linkedSignal(() => this.nextRow())
  readonly rowCount = signal(5)
  readonly rowSize = signal(10)
  private labels = computed(() => getRowLabels(this.firstRow(), this.rowCount()))
  readonly range = computed(() => ({ first: this.labels()[0], last: this.labels().at(-1), size: this.rowSize() }))
  readonly rowError = computed(() => {
    if (!this.labels().length) return 'site.layout.row.error.label'
    return hasRow(this.block(), this.labels()) ? 'site.layout.row.error.exists' : undefined
  })

  constructor() {
    effect(() => {
      if (this.validate()) this.fg.markAllAsTouched()
    })
    this.fg.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => this.changed.emit({ ...this.block(), ...this.fg.getRawValue() }))
  }

  ngOnInit() {
    const { type, name, capacity, accessible } = this.block()
    if (type === 'STANDING') this.fg.controls.capacity.setValidators([Validators.required, Validators.min(0), Validators.max(1000000), Validators.pattern(/^\d+$/)])
    this.fg.reset({ name, capacity, accessible }, { emitEvent: false })
  }

  editPattern(text: string) {
    this.pattern.set(text)
    this.patternError.set(undefined)
  }

  applyPattern() {
    const sizes = parseRowSizes(this.pattern())
    if (sizes) this.applySizes(sizes)
    else if (this.pattern().trim() || this.rows().length > 0) this.patternError.set('site.layout.row.error.pattern')
  }

  setRowCount(count: number) {
    const sizes = getRowSizes(this.block())
    const size = sizes.at(-1) ?? this.rowSize()
    this.applySizes(Array.from({ length: count }, (_, index) => sizes[index] ?? size))
  }

  resizeStage(size: { width?: number; height?: number }) {
    this.changed.emit(resizeTo(this.block(), size))
  }

  add() {
    if (this.rowError()) return
    this.changed.emit(addRows(this.block(), this.labels(), this.rowSize()))
  }

  resize(label: string, size: number) {
    this.changed.emit(resizeRow(this.block(), label, size))
  }

  remove(label: string) {
    this.changed.emit(removeRow(this.block(), label))
  }

  private applySizes(sizes: number[]) {
    const block = setRowSizes(this.block(), sizes)
    if (!block) return this.patternError.set('site.layout.row.error.next')
    this.pattern.set(sizes.join('-'))
    this.changed.emit(block)
  }
}
