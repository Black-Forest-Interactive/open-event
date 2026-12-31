import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, output, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AccountDisableRequest, AccountReviewInfo, AccountService } from '@open-event/admin'
import { Account } from '@open-event/core'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AvatarComponent } from '@open-event/ui'
import { forkJoin, Observable, switchMap } from 'rxjs'
import { OpenTaskService } from '../../../shared/open-task.service'
import { AccountChangeDialogComponent } from '../account-change-dialog/account-change-dialog.component'
import { AccountDisableComponent } from '../account-disable/account-disable.component'
import { AccountDisabledInfoComponent } from '../account-disabled-info/account-disabled-info.component'
import { AccountSignalsComponent } from '../account-signals/account-signals.component'

@Component({
  selector: 'admin-account-details-person',
  templateUrl: './account-details-person.component.html',
  imports: [DatePipe, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, AvatarComponent, AccountDisableComponent, AccountDisabledInfoComponent, AccountSignalsComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountDetailsPersonComponent {
  private service = inject(AccountService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private openTaskService = inject(OpenTaskService)

  readonly data = input.required<Account>()
  readonly changed = output<void>()

  private personResource = resource({
    params: () => this.data(),
    loader: ({ params, abortSignal }) =>
      toPromise(forkJoin({ review: this.service.getReview(params.id), profile: this.service.getProfile(params.id), preferences: this.service.getPreferences(params.id) }), abortSignal)
  })

  readonly loading = this.personResource.isLoading
  readonly failed = computed(() => !!this.personResource.error())
  readonly person = computed(() => (this.personResource.hasValue() ? this.personResource.value() : undefined))
  readonly review = linkedSignal<AccountReviewInfo | undefined>(() => this.person()?.review)
  readonly status = computed(() => this.review()?.status ?? this.data().status)
  readonly name = computed(() => {
    const profile = this.person()?.profile
    return `${profile?.firstName ?? ''} ${profile?.lastName ?? ''}`.trim() || this.data().name
  })
  readonly disabling = signal(false)
  readonly processing = signal(false)

  edit() {
    this.dialog
      .open(AccountChangeDialogComponent, { width: '400px', data: { ...this.person()?.profile, id: this.data().id } })
      .afterClosed()
      .subscribe((account) => {
        if (account) this.changed.emit()
      })
  }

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
        this.openTaskService.reload()
        this.toast.success(this.translate.instant(message))
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('account.review.message.failed'))
      }
    })
  }
}
