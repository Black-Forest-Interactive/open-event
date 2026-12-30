import { ChangeDetectionStrategy, Component, input, output } from '@angular/core'
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { MatOption, MatSelect } from '@angular/material/select'
import { TranslatePipe } from '@ngx-translate/core'
import { ACCOUNT_DISABLED_REASONS, AccountDisabledReason, AccountDisableRequest } from '@open-event/admin'

@Component({
  selector: 'admin-account-disable',
  templateUrl: './account-disable.component.html',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatInput, MatOption, MatSelect, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountDisableComponent {
  readonly processing = input(false)
  readonly submitted = output<AccountDisableRequest>()
  readonly canceled = output<void>()

  readonly reasons = ACCOUNT_DISABLED_REASONS
  readonly fg = new FormGroup({
    reason: new FormControl<AccountDisabledReason | null>(null, Validators.required),
    note: new FormControl('', { nonNullable: true, validators: Validators.maxLength(2000) })
  })

  submit() {
    const { reason, note } = this.fg.getRawValue()
    if (this.fg.invalid || !reason) {
      this.fg.markAllAsTouched()
      return
    }
    this.submitted.emit(new AccountDisableRequest(reason, note.trim()))
  }
}
