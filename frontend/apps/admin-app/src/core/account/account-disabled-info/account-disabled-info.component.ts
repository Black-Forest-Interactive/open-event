import { ChangeDetectionStrategy, Component, input } from '@angular/core'
import { DatePipe } from '@angular/common'
import { TranslatePipe } from '@ngx-translate/core'
import { AccountReviewDisabledInfo } from '@open-event/admin'

@Component({
  selector: 'admin-account-disabled-info',
  templateUrl: './account-disabled-info.component.html',
  imports: [DatePipe, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountDisabledInfoComponent {
  readonly info = input.required<AccountReviewDisabledInfo>()
}
