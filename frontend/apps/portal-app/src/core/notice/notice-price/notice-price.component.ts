import { DecimalPipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, input } from '@angular/core'
import { TranslatePipe } from '@ngx-translate/core'
import { NoticeChangeRequest } from '@open-event/portal'

@Component({
  selector: 'portal-notice-price',
  templateUrl: './notice-price.component.html',
  imports: [DecimalPipe, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class NoticePriceComponent {
  notice = input.required<Pick<NoticeChangeRequest, 'priceType' | 'price'>>()
}
