import { computed, inject, Injectable, resource } from '@angular/core'
import { AccountService, IssueService, MailService } from '@open-event/admin'
import { AuthService, Page, toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { Roles } from './roles'

@Injectable({ providedIn: 'root' })
export class OpenTaskService {
  private accountService = inject(AccountService)
  private issueService = inject(IssueService)
  private mailService = inject(MailService)
  private authService = inject(AuthService)

  private accounts = this.count(Roles.ACCOUNT_ADMIN, () => this.accountService.getByStatus('NEW', 0, 1))
  private issues = this.count(Roles.ISSUE_ADMIN, () => this.issueService.getUnresolvedIssues(0, 1))
  private mails = this.count(Roles.MAIL_ADMIN, () => this.mailService.getFailedJobs(0, 1))
  private all = [this.accounts, this.issues, this.mails]

  readonly newAccounts = computed(() => (this.accounts.hasValue() ? this.accounts.value() : 0))
  readonly openIssues = computed(() => (this.issues.hasValue() ? this.issues.value() : 0))
  readonly failedMails = computed(() => (this.mails.hasValue() ? this.mails.value() : 0))
  readonly loading = computed(() => this.all.some((entry) => entry.isLoading()))
  readonly failed = computed(() => this.all.some((entry) => !!entry.error()))

  reload() {
    this.all.forEach((entry) => entry.reload())
  }

  private count(role: string, load: () => Observable<Page<unknown>>) {
    return resource({
      params: () => (this.authService.hasRole(role) ? true : undefined),
      loader: async ({ abortSignal }) => (await toPromise(load(), abortSignal)).totalSize
    })
  }
}
