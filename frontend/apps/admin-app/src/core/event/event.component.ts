import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core'
import { HttpResponse } from '@angular/common/http'
import { MatButton } from '@angular/material/button'
import { MatCard } from '@angular/material/card'
import { MatIcon } from '@angular/material/icon'
import { MatMenuModule } from '@angular/material/menu'
import { PageEvent } from '@angular/material/paginator'
import { MatProgressSpinner } from '@angular/material/progress-spinner'
import { Sort } from '@angular/material/sort'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { EventService, ExportService } from '@open-event/admin'
import { defaultEventSearchRequest, EventSearchEntry } from '@open-event/core'
import { download } from '@open-event/shared'
import { EventRangePickerComponent, EventRangeSelection } from '@open-event/ui'
import { DateTime } from 'luxon'
import { Observable } from 'rxjs'
import { BoardComponent, BoardFilters, BoardToolbarActions } from '../../shared/board/board.component'
import { ConfirmService } from '../../shared/confirm.service'
import { EventTableComponent } from './event-table/event-table.component'

@Component({
  selector: 'admin-event',
  templateUrl: './event.component.html',
  imports: [MatButton, MatCard, MatIcon, MatMenuModule, MatProgressSpinner, TranslatePipe, EventRangePickerComponent, BoardComponent, BoardFilters, BoardToolbarActions, EventTableComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventComponent implements OnInit {
  private service = inject(EventService)
  private exportService = inject(ExportService)
  private confirm = inject(ConfirmService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)

  readonly reloading = signal(false)
  readonly exporting = signal(false)
  readonly showHistory = signal(false)
  readonly filtered = signal(false)
  readonly pageSize = signal(25)
  readonly pageNumber = signal(0)
  readonly totalElements = signal(0)
  readonly data = signal<EventSearchEntry[]>([])
  private sort: Sort | undefined = undefined
  private request = defaultEventSearchRequest()

  set fullTextSearch(value: string) {
    if (this.request.fullTextSearch === value) return
    this.request.fullTextSearch = value
    this.search()
  }

  ngOnInit() {
    this.resetFilter()
  }

  search() {
    this.load(0, this.pageSize())
  }

  handlePageChange(event: PageEvent) {
    this.load(event.pageIndex, event.pageSize)
  }

  handleSortChange(event: Sort) {
    this.sort = event
    this.search()
  }

  handleRangeChanged(event: EventRangeSelection) {
    if (!event.from && !event.to) return
    this.request.from = event.from?.toISODate() ?? ''
    this.request.to = event.to?.toISODate() ?? ''
    this.filtered.set(true)
    this.search()
  }

  toggleHistory() {
    this.showHistory.update((value) => !value)
    this.request.from = this.showHistory() ? '' : this.getToday()
    this.search()
  }

  resetFilter() {
    this.request.from = this.getToday()
    this.request.to = ''
    this.showHistory.set(false)
    this.filtered.set(false)
    this.search()
  }

  publish(entry: EventSearchEntry) {
    this.service.publish(entry.id).subscribe({
      next: () => {
        this.toast.success(this.translate.instant('event.message.published'))
        this.load(this.pageNumber(), this.pageSize())
      },
      error: () => this.toast.error(this.translate.instant('action.failed'))
    })
  }

  delete(entry: EventSearchEntry) {
    this.confirm
      .run({ title: 'event.dialog.delete.title', text: 'event.dialog.delete.question', details: [entry.title] }, () => this.service.deleteEvent(entry.id))
      .subscribe(() => this.load(this.pageNumber(), this.pageSize()))
  }

  export(type: 'exportEvents' | 'exportCards' | 'exportNotice' | 'exportSummary') {
    this.runExport(this.exportService[type](this.request))
  }

  exportSingle(entry: EventSearchEntry) {
    this.runExport(this.exportService.exportEvent(entry.id))
  }

  exportMail() {
    this.exportService.exportEventsToEmail(this.request).subscribe({
      next: () => this.toast.success(this.translate.instant('backoffice.export.action.mail.success')),
      error: () => this.toast.error(this.translate.instant('backoffice.export.action.mail.failed'))
    })
  }

  private runExport(action: Observable<HttpResponse<Blob>>) {
    if (this.exporting()) return
    this.exporting.set(true)
    action.subscribe({
      next: (response) => {
        download(response)
        this.exporting.set(false)
      },
      error: () => {
        this.exporting.set(false)
        this.toast.error(this.translate.instant('backoffice.export.action.mail.failed'))
      }
    })
  }

  private getToday() {
    return DateTime.now().toISODate() ?? ''
  }

  private load(page: number, size: number) {
    if (this.reloading()) return
    this.reloading.set(true)
    this.service.search(this.request, page, size, this.sort).subscribe({
      next: ({ result }) => {
        this.data.set(result.content)
        this.pageSize.set(result.pageable.size)
        this.pageNumber.set(result.pageable.number)
        this.totalElements.set(result.totalSize)
        this.reloading.set(false)
      },
      error: () => {
        this.toast.error(this.translate.instant('event.message.loadFailed'))
        this.reloading.set(false)
      }
    })
  }
}
