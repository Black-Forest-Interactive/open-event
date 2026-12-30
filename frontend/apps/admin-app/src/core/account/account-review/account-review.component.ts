import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatCard } from '@angular/material/card'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AccountDisableRequest, AccountReviewInfo, AccountService } from '@open-event/admin'
import { AccountStatus } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { Observable } from 'rxjs'
import { AccountDisableComponent } from '../account-disable/account-disable.component'
import { AccountDisabledInfoComponent } from '../account-disabled-info/account-disabled-info.component'
import { BoardComponent } from '../../../shared/board/board.component'

@Component({
  selector: 'admin-account-review',
  templateUrl: './account-review.component.html',
  imports: [DatePipe, AccountDisableComponent, AccountDisabledInfoComponent, RouterLink, MatButton, MatCard, MatCheckbox, MatPaginator, TranslatePipe, AccountDisplayNamePipe, BoardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountReviewComponent {
  private service = inject(AccountService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private location = inject(Location)

  readonly statuses: AccountStatus[] = ['NEW', 'CONFIRMED', 'INACTIVE', 'DISABLED']
  readonly status = signal<AccountStatus>('NEW')
  readonly size = signal(25)
  readonly page = linkedSignal({ source: this.status, computation: () => 0 })
  readonly processing = signal(false)

  private accountResource = resource({
    params: () => ({ status: this.status(), page: this.page(), size: this.size() }),
    loader: ({ params, abortSignal }) => toPromise(this.service.getByStatus(params.status, params.page, params.size), abortSignal)
  })

  readonly loading = this.accountResource.isLoading
  readonly failed = computed(() => !!this.accountResource.error())
  readonly total = computed(() => (this.accountResource.hasValue() ? this.accountResource.value().totalSize : 0))
  readonly entries = computed(() => (this.accountResource.hasValue() ? this.accountResource.value().content : []))
  readonly selected = linkedSignal<AccountReviewInfo[], number[]>({ source: this.entries, computation: () => [] })
  readonly disabling = linkedSignal<AccountReviewInfo[], number | undefined>({ source: this.entries, computation: () => undefined })
  readonly selectable = computed(() => this.entries().filter((e) => !e.confirmed && e.status !== 'DISABLED'))
  readonly allSelected = computed(() => this.selectable().length > 0 && this.selected().length === this.selectable().length)

  back() {
    this.location.back()
  }

  reload() {
    this.accountResource.reload()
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

  confirm() {
    this.change(this.service.confirmAccounts(this.selected()), 'account.review.message.confirmed')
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
