import { computed, effect, inject, Injectable, resource, Signal } from '@angular/core'
import { LangChangeEvent, TranslateService } from '@ngx-translate/core'
import { map } from 'rxjs'
import { MatDialog } from '@angular/material/dialog'
import { Account, AccountInfo, AccountValidationResult, Profile } from '@open-event/core'
import { AuthService, ConfirmDialogComponent, getDeniedCode, toPromise } from '@open-event/shared'
import { toSignal } from '@angular/core/rxjs-interop'
import { AccountService } from '@open-event/portal'

@Injectable({
  providedIn: 'root'
})
export class AppService {
  readonly authService = inject(AuthService)
  private readonly accountService = inject(AccountService)
  private readonly translate = inject(TranslateService)
  readonly lang: Signal<string> = toSignal(this.translate.onLangChange.pipe(map((e: LangChangeEvent) => e.lang)), { initialValue: this.translate.getCurrentLang() ?? 'de' })
  private readonly dialog = inject(MatDialog)
  private readonly validationResource = resource<AccountValidationResult, string>({
    params: () => this.translate.getCurrentLang() ?? 'de',
    loader: ({ params: lang, abortSignal }) => toPromise(this.accountService.validate(lang), abortSignal)
  })

  private readonly validation = computed(() => (this.validationResource.hasValue() ? this.validationResource.value() : undefined))

  readonly denied = computed(() => getDeniedCode(this.validationResource.error()))
  readonly account = computed<Account | undefined>(() => this.validation()?.account)
  readonly profile = computed<Profile | undefined>(() => this.validation()?.profile)
  readonly info = computed<AccountInfo | undefined>(() => this.validation()?.info)
  readonly isValidated = computed(() => !!this.validation())

  constructor() {
    effect(() => {
      if (this.denied()) this.translate.use(navigator.language.startsWith('en') ? 'en' : 'de')
    })
    effect(() => {
      const result = this.validation()
      if (!result) return
      this.translate.setFallbackLang('en')
      this.translate.use(result.profile.language)
    })
  }

  logout() {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      width: '250px',
      data: { title: 'user.logout.confirm.Title', text: 'user.logout.confirm.Text' }
    })
    dialogRef.afterClosed().subscribe((result) => {
      if (result) this.authService.logout()
    })
  }
}
