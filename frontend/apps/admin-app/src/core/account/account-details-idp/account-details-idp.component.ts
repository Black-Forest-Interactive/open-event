import { ChangeDetectionStrategy, Component, computed, effect, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AccountIdpChangeRequest, AccountIdpInfo, AccountIdpService } from '@open-event/admin'
import { Account } from '@open-event/core'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'

@Component({
  selector: 'admin-account-details-idp',
  templateUrl: './account-details-idp.component.html',
  imports: [ReactiveFormsModule, MatButton, MatCheckbox, MatFormFieldModule, MatInput, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountDetailsIdpComponent {
  private service = inject(AccountIdpService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly data = input.required<Account>()
  private infoResource = resource({
    params: () => this.data().id,
    loader: (p) => toPromise(this.service.getInfo(p.params), p.abortSignal)
  })

  readonly processing = signal(false)
  readonly loading = computed(() => this.infoResource.isLoading() || this.processing())
  readonly failed = computed(() => !!this.infoResource.error())
  readonly info = linkedSignal<AccountIdpInfo | undefined>(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  readonly user = computed(() => this.info()?.user ?? undefined)
  readonly members = computed(
    () =>
      this.user()
        ?.groups.filter((g) => g.member)
        .map((g) => g.id) ?? []
  )
  readonly editable = computed(
    () =>
      this.user()
        ?.groups.filter((g) => g.editable && !this.info()?.own)
        .map((g) => g.id) ?? []
  )
  readonly selected = linkedSignal(() => this.members())
  readonly groupsChanged = computed(() => this.selected().length !== this.members().length || this.selected().some((id) => !this.members().includes(id)))

  readonly fg = new FormGroup({
    firstName: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(255)] }),
    lastName: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(255)] }),
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] })
  })

  constructor() {
    effect(() => {
      const user = this.user()
      if (user) this.fg.reset({ firstName: user.firstName, lastName: user.lastName, email: user.email })
    })
  }

  reload() {
    this.infoResource.reload()
  }

  save() {
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const { firstName, lastName, email } = this.fg.getRawValue()
    this.change(this.service.update(this.data().id, new AccountIdpChangeRequest(firstName.trim(), lastName.trim(), email.trim())))
  }

  toggle(id: string) {
    this.selected.update((ids) => (ids.includes(id) ? ids.filter((i) => i !== id) : [...ids, id]))
  }

  saveGroups() {
    this.change(
      this.service.setGroups(
        this.data().id,
        this.selected().filter((id) => this.editable().includes(id))
      )
    )
  }

  syncEnabled() {
    this.change(this.service.syncEnabled(this.data().id))
  }

  sendVerification() {
    this.run(this.service.sendVerification(this.data().id), 'account.idp.message.mailSent')
  }

  sendPasswordReset() {
    this.run(this.service.sendPasswordReset(this.data().id), 'account.idp.message.mailSent')
  }

  logout() {
    this.run(this.service.logout(this.data().id), 'account.idp.message.loggedOut')
  }

  private change(action: Observable<AccountIdpInfo>) {
    this.run(action, 'account.idp.message.saved', (info) => this.info.set(info))
  }

  private run<T>(action: Observable<T>, message: string, success?: (value: T) => void) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: (value) => {
        success?.(value)
        this.processing.set(false)
        this.toast.success(this.translate.instant(message))
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('account.idp.message.failed'))
      }
    })
  }
}
