import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatButton } from '@angular/material/button'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AccountDisableRequest, AccountReviewInfo, AccountService } from '@open-event/admin'
import { Account } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { Observable, switchMap } from 'rxjs'
import { AccountDisableComponent } from '../account-disable/account-disable.component'
import { AccountDisabledInfoComponent } from '../account-disabled-info/account-disabled-info.component'
import { BoardCardComponent } from '../../../shared/board-card/board-card.component'

@Component({
  selector: 'admin-account-details-title',
  imports: [AccountDisableComponent, AccountDisabledInfoComponent, TranslatePipe, DatePipe, MatButton, BoardCardComponent],
  templateUrl: './account-details-title.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './account-details-title.component.scss'
})
export class AccountDetailsTitleComponent {
  private service = inject(AccountService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  data = input.required<Account>()
  private reviewResource = resource({
    params: () => this.data().id,
    loader: (p) => toPromise(this.service.getReview(p.params), p.abortSignal)
  })
  readonly review = linkedSignal<AccountReviewInfo | undefined>(() => (this.reviewResource.hasValue() ? this.reviewResource.value() : undefined))
  readonly status = computed(() => this.review()?.status ?? this.data().status)
  readonly disabling = signal(false)
  readonly processing = signal(false)

  confirm() {
    const id = this.data().id
    this.change(this.service.confirmAccounts([id]).pipe(switchMap(() => this.service.getReview(id))), 'account.review.message.confirmed')
  }

  disable(request: AccountDisableRequest) {
    this.change(this.service.disableAccount(this.data().id, request), 'account.review.message.disabled')
  }

  enable() {
    this.change(this.service.enableAccount(this.data().id), 'account.review.message.enabled')
  }

  private change(action: Observable<AccountReviewInfo>, message: string) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: (review) => {
        this.review.set(review)
        this.disabling.set(false)
        this.processing.set(false)
        this.toast.success(this.translate.instant(message))
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('account.review.message.failed'))
      }
    })
  }
}
