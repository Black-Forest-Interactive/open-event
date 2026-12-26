import { Component, output, signal, ChangeDetectionStrategy } from '@angular/core'
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms'
import { MatIcon } from '@angular/material/icon'
import { MatError, MatFormField, MatFormFieldModule } from '@angular/material/form-field'
import { MatDatepickerModule, MatDatepickerToggle, MatDateRangeInput, MatDateRangePicker } from '@angular/material/datepicker'
import { MatButton } from '@angular/material/button'
import { TranslatePipe } from '@ngx-translate/core'
import { DateTime } from 'luxon'
import { EventBoardDateRange } from './event-board-date-filter.model'

@Component({
  selector: 'lib-event-board-date-filter',
  templateUrl: './event-board-date-filter.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    MatIcon,
    MatFormField,
    MatError,
    MatFormFieldModule,
    MatDatepickerModule,
    MatDateRangeInput,
    MatDatepickerToggle,
    MatDateRangePicker,
    MatButton,
    ReactiveFormsModule,
    TranslatePipe
  ]
})
export class EventBoardDateFilterComponent {
  rangeChanged = output<EventBoardDateRange>()
  filterReset = output()

  readonly preselection = signal<string | undefined>(undefined)

  readonly presets = [
    { value: 'today', icon: 'today', label: 'event.filter.range.today' },
    { value: 'this_week', icon: 'date_range', label: 'event.filter.range.week' },
    { value: 'next_week', icon: 'next_week', label: 'event.filter.range.next' }
  ]

  readonly range = new FormGroup({
    start: new FormControl<DateTime | null>(null),
    end: new FormControl<DateTime | null>(null)
  })

  onDateRangePickerClosed() {
    if (!this.range.valid) return
    this.preselection.set(undefined)
    const { start, end } = this.range.value
    this.emit(start ?? null, end ?? null)
  }

  togglePreset(value: string) {
    if (this.preselection() === value) {
      this.preselection.set(undefined)
      this.applyRange(null, null)
      return
    }
    this.preselection.set(value)
    if (value === 'today') {
      const now = DateTime.now()
      this.applyRange(now, now)
    } else if (value === 'this_week') {
      const now = DateTime.now()
      this.applyRange(now.startOf('week'), now.endOf('week'))
    } else if (value === 'next_week') {
      const next = DateTime.now().plus({ weeks: 1 })
      this.applyRange(next.startOf('week'), next.endOf('week'))
    }
  }

  onReset() {
    this.preselection.set(undefined)
    this.range.setValue({ start: null, end: null })
    this.filterReset.emit()
  }

  private applyRange(start: DateTime | null, end: DateTime | null) {
    this.range.setValue({ start, end })
    this.emit(start, end)
  }

  private emit(start: DateTime | null, end: DateTime | null) {
    this.rangeChanged.emit({
      start: start?.startOf('day').toISODate() ?? undefined,
      end: end?.endOf('day').toISODate() ?? undefined
    })
  }
}
