import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { AuthService } from '../auth/auth.service'
import { AccountDeniedCode } from './account-denied.util'

@Component({
  selector: 'lib-account-denied',
  templateUrl: './account-denied.component.html',
  imports: [MatButton, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountDeniedComponent {
  readonly code = input.required<AccountDeniedCode>()
  readonly authService = inject(AuthService)
}
