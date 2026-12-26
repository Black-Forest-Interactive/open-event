import { ChangeDetectionStrategy, Component, computed, input, linkedSignal, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { LoadingBarComponent } from '@open-event/shared'
import { DateTime } from 'luxon'
import { getCategoryStyle } from '../../category/category-style'
import { EventBoardEntry } from '../event-board.api'
import { EventBoardRowComponent } from '../event-row/event-row.component'

@Component({
  selector: 'lib-event-board-calendar',
  templateUrl: './event-board-calendar.component.html',
  styleUrl: './event-board-calendar.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [LoadingBarComponent, EventBoardRowComponent, DatePipe, RouterLink, MatIconButton, MatIcon, TranslatePipe]
})
export class EventBoardCalendarComponent {
  entries = input.required<EventBoardEntry[]>()
  reloading = input(false)

  private month = signal(DateTime.now().startOf('month'))
  readonly selectedDate = linkedSignal<DateTime, string>({ source: this.month, computation: (month) => (month.hasSame(DateTime.now(), 'month') ? toDateKey(DateTime.now()) : '') })

  readonly monthStart = computed(() => toDateKey(this.month()))
  private entriesByDate = computed(() => {
    const days = new Map<string, EventBoardEntry[]>()
    for (const entry of this.entries()) {
      const key = entry.start.substring(0, 10)
      days.set(key, [...(days.get(key) ?? []), entry])
    }
    return days
  })
  readonly days = computed(() => {
    const month = this.month()
    const first = month.startOf('week')
    const weeks = Math.ceil(month.endOf('month').endOf('week').diff(first, 'weeks').weeks)
    const today = toDateKey(DateTime.now())
    return Array.from({ length: weeks * 7 }, (_, index) => {
      const day = first.plus({ days: index })
      const date = toDateKey(day)
      const events = (this.entriesByDate().get(date) ?? []).map((entry) => ({ entry, style: getCategoryStyle(entry.categories[0] ?? '') }))
      return { date, inMonth: day.hasSame(month, 'month'), today: date === today, events }
    })
  })
  readonly weekdays = computed(() => this.days().slice(0, 7).map((day) => day.date))
  readonly selectedEntries = computed(() => this.entriesByDate().get(this.selectedDate()) ?? [])

  changeMonth(offset: number) {
    this.month.update((month) => month.plus({ months: offset }))
  }
}

function toDateKey(date: DateTime): string {
  return date.toFormat('yyyy-MM-dd')
}
