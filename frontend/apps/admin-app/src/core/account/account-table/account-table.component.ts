import { Component, input, output, ChangeDetectionStrategy } from '@angular/core'
import { AccountSearchEntry } from '@open-event/core'
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator'
import { MatMenuModule } from '@angular/material/menu'
import { MatTableModule } from '@angular/material/table'
import { MatIconModule } from '@angular/material/icon'
import { MatButtonModule } from '@angular/material/button'
import { TranslatePipe } from '@ngx-translate/core'
import { RouterLink } from '@angular/router'

@Component({
  selector: 'admin-account-table',
  imports: [MatIconModule, MatButtonModule, MatMenuModule, MatPaginatorModule, MatTableModule, TranslatePipe, RouterLink],
  templateUrl: './account-table.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './account-table.component.scss'
})
export class AccountTableComponent {
  data = input.required<AccountSearchEntry[]>()
  reloading = input.required<boolean>()
  pageNumber = input.required<number>()
  pageSize = input.required<number>()
  totalElements = input.required<number>()

  pageEvent = output<PageEvent>()
  createEvent = output<AccountSearchEntry>()
  editEvent = output<AccountSearchEntry>()
  deleteEvent = output<AccountSearchEntry>()
  displayedColumns: string[] = ['person', 'name', 'phone', 'cmd']

  getName(entry: AccountSearchEntry): string {
    return entry.firstName && entry.lastName && entry.firstName !== entry.lastName ? `${entry.firstName} ${entry.lastName}` : entry.name
  }

  getPhones(entry: AccountSearchEntry): string[] {
    return [...new Set([entry.phone, entry.mobile])].filter((phone) => !!phone)
  }
}
