import { ChangeDetectionStrategy, Component, computed, effect, inject, resource } from '@angular/core'
import { DatePipe } from '@angular/common'
import { Router, RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { EventService, HistoryService } from '@open-event/admin'
import { HistoryEntry } from '@open-event/core'
import { AuthService, toPromise } from '@open-event/shared'
import { catchError, forkJoin, map, Observable, of, switchMap } from 'rxjs'
import { BoardComponent } from '../board/board.component'
import { DashboardService } from '../dashboard/dashboard.service'
import { OpenTaskService } from '../open-task.service'
import { Roles } from '../roles'

const LINKS = ['/event', '/account', '/site', '/group', '/module']

interface HistoryLine {
  entry: HistoryEntry
  title: string
  change: string
}

@Component({
  selector: 'admin-start',
  templateUrl: './start.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIcon, TranslatePipe, BoardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class StartComponent {
  private dashboardService = inject(DashboardService)
  private historyService = inject(HistoryService)
  private eventService = inject(EventService)
  private authService = inject(AuthService)
  private router = inject(Router)
  readonly taskService = inject(OpenTaskService)

  readonly tasks = computed(() =>
    [
      { key: 'account', icon: 'how_to_reg', url: '/account/review', params: {}, count: this.taskService.newAccounts() },
      { key: 'issue', icon: 'bug_report', url: '/issue', params: {}, count: this.taskService.openIssues() },
      { key: 'mail', icon: 'mail', url: '/mail', params: { status: 'FAILED' }, count: this.taskService.failedMails() }
    ].filter((task) => task.count > 0)
  )
  readonly links = computed(() =>
    this.dashboardService
      .navGroups()
      .flatMap((group) => group.items)
      .filter((item) => LINKS.includes(item.url))
  )

  readonly showHistory = computed(() => this.authService.hasRole(Roles.HISTORY_ADMIN))
  private historyResource = resource({
    params: () => (this.showHistory() ? true : undefined),
    loader: ({ abortSignal }) => toPromise(this.historyService.getAllHistoryEntries(0, 5).pipe(switchMap((page) => this.addTitles(page.content))), abortSignal)
  })
  readonly history = computed(() => (this.historyResource.hasValue() ? this.historyResource.value() : []))
  readonly historyFailed = computed(() => !!this.historyResource.error())
  readonly loading = computed(() => this.taskService.loading() || this.historyResource.isLoading())

  constructor() {
    this.taskService.reload()
    effect(() => {
      if (this.dashboardService.empty()) this.router.navigateByUrl('/forbidden', { replaceUrl: true }).then()
    })
  }

  reload() {
    this.taskService.reload()
    this.historyResource.reload()
  }

  private addTitles(entries: HistoryEntry[]): Observable<HistoryLine[]> {
    const ids = [...new Set(entries.map((entry) => entry.eventId))]
    if (ids.length === 0) return of([])
    const titles$ = forkJoin(ids.map((id) => this.getTitle(id)))
    return titles$.pipe(map((titles) => entries.map((entry) => ({ entry, title: titles[ids.indexOf(entry.eventId)], change: entry.message.replace(/[.-]/g, '_') }))))
  }

  private getTitle(id: number): Observable<string> {
    return this.eventService.getEvent(id).pipe(
      map((event) => event.title),
      catchError(() => of(''))
    )
  }
}
