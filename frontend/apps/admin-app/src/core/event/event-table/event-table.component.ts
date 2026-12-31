import { ChangeDetectionStrategy, Component, input, output } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatMenuModule } from '@angular/material/menu'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { MatSortModule, Sort } from '@angular/material/sort'
import { MatTableModule } from '@angular/material/table'
import { RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { EventSearchEntry } from '@open-event/core'
import { AccountDisplayNamePipe } from '@open-event/ui'

@Component({
  selector: 'admin-event-table',
  templateUrl: './event-table.component.html',
  imports: [DatePipe, MatIconButton, MatIcon, MatMenuModule, MatPaginator, MatSortModule, MatTableModule, RouterLink, TranslatePipe, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventTableComponent {
  data = input.required<EventSearchEntry[]>()
  reloading = input.required<boolean>()
  pageNumber = input.required<number>()
  pageSize = input.required<number>()
  totalElements = input.required<number>()

  pageEvent = output<PageEvent>()
  sortEvent = output<Sort>()
  deleteEvent = output<EventSearchEntry>()
  exportEvent = output<EventSearchEntry>()
  publishEvent = output<EventSearchEntry>()

  displayedColumns: string[] = ['title', 'date', 'participants', 'published', 'updated', 'cmd']
}
