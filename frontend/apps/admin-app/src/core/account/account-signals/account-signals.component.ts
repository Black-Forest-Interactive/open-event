import { ChangeDetectionStrategy, Component, input } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { AccountReviewInfo } from '@open-event/admin'

@Component({
  selector: 'admin-account-signals',
  templateUrl: './account-signals.component.html',
  imports: [DatePipe, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountSignalsComponent {
  readonly info = input.required<AccountReviewInfo>()
}
