import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatIcon } from '@angular/material/icon'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AccountDisableRequest, AccountReviewInfo, AccountService } from '@open-event/admin'
import { AccountStatus } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, BoardSearchComponent } from '@open-event/ui'
import { forkJoin, Observable } from 'rxjs'
import { AccountDisableComponent } from '../account-disable/account-disable.component'
import { AccountDisabledInfoComponent } from '../account-disabled-info/account-disabled-info.component'
import { AccountSignalsComponent } from '../account-signals/account-signals.component'
import { BoardComponent } from '../../../shared/board/board.component'
import { OpenTaskService } from '../../../shared/open-task.service'

@Component({
  selector: 'admin-account-review',
  templateUrl: './account-review.component.html',
  styleUrl: './account-review.component.scss',
  imports: [
    DatePipe,
    AccountDisableComponent,
    AccountDisabledInfoComponent,
    AccountSignalsComponent,
    RouterLink,
    MatButton,
    MatIcon,
    MatCheckbox,
    MatPaginator,
    TranslatePipe,
    AccountDisplayNamePipe,
    BoardComponent,
    BoardSearchComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountReviewComponent {
  private service = inject(AccountService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private location = inject(Location)
  private openTaskService = inject(OpenTaskService)

  readonly statuses: AccountStatus[] = ['NEW', 'CONFIRMED', 'INACTIVE', 'DISABLED']
  readonly status = signal<AccountStatus>('NEW')
  readonly size = signal(25)
  readonly search = signal('')
  readonly page = linkedSignal({ source: () => [this.status(), this.search()], computation: () => 0 })
  readonly processing = signal(false)

  private accountResource = resource({
    params: () => ({ status: this.status(), search: this.search().trim(), page: this.page(), size: this.size() }),
    loader: ({ params, abortSignal }) => toPromise(this.service.getByStatus(params.status, params.page, params.size, params.search), abortSignal)
  })

  private countResource = resource({
    loader: ({ abortSignal }) => toPromise(forkJoin(this.statuses.map((status) => this.service.getByStatus(status, 0, 1))), abortSignal)
  })

  readonly counts = computed(() => (this.countResource.hasValue() ? this.countResource.value().map((page) => page.totalSize) : []))
  readonly loading = this.accountResource.isLoading
  readonly failed = computed(() => !!this.accountResource.error())
  readonly total = computed(() => (this.accountResource.hasValue() ? this.accountResource.value().totalSize : 0))
  readonly entries = computed(() => (this.accountResource.hasValue() ? this.accountResource.value().content : []))
  readonly selected = linkedSignal<AccountReviewInfo[], number[]>({ source: this.entries, computation: () => [] })
  readonly opened = linkedSignal<AccountStatus, number | undefined>({ source: this.status, computation: () => undefined })
  readonly current = computed(() => this.entries().find((e) => e.account.id === this.opened()) ?? this.entries()[0])
  readonly detail = computed(() => this.current()?.account.id === this.opened())
  readonly disabling = linkedSignal({ source: this.current, computation: () => false })
  readonly selectable = computed(() => this.entries().filter((e) => !e.confirmed && e.status !== 'DISABLED'))
  readonly allSelected = computed(() => this.selectable().length > 0 && this.selected().length === this.selectable().length)

  back() {
    this.location.back()
  }

  reload() {
    this.accountResource.reload()
    this.countResource.reload()
    this.openTaskService.reload()
  }

  changePage(event: PageEvent) {
    this.size.set(event.pageSize)
    this.page.set(event.pageIndex)
  }

  toggle(id: number) {
    this.selected.update((ids) => (ids.includes(id) ? ids.filter((i) => i !== id) : [...ids, id]))
  }

  toggleAll() {
    this.selected.set(this.allSelected() ? [] : this.selectable().map((e) => e.account.id))
  }

  selectAccount(entry: AccountReviewInfo) {
    this.opened.set(entry.account.id)
  }

  confirm(ids: number[]) {
    this.change(this.service.confirmAccounts(ids), 'account.review.message.confirmed')
  }

  disable(entry: AccountReviewInfo, request: AccountDisableRequest) {
    this.change(this.service.disableAccount(entry.account.id, request), 'account.review.message.disabled')
  }

  enable(entry: AccountReviewInfo) {
    this.change(this.service.enableAccount(entry.account.id), 'account.review.message.enabled')
  }

  private change(action: Observable<unknown>, message: string) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: () => this.finish(message, true),
      error: () => this.finish('account.review.message.failed', false)
    })
  }

  private finish(message: string, success: boolean) {
    this.processing.set(false)
    const text = this.translate.instant(message)
    if (success) this.toast.success(text)
    else this.toast.error(text)
    this.page.set(0)
    this.reload()
  }
}
