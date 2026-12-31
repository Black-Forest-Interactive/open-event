import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { NoticeStatus } from '@open-event/core'
import { NoticeChangeRequest } from '@open-event/portal'
import { NoticePriceComponent } from '../notice-price/notice-price.component'
import { getAge, getCategoryIcon } from '../notice.util'

const STATUS_ICONS: Partial<Record<NoticeStatus, string>> = {
  REQUESTED: 'hourglass_top',
  REJECTED: 'block',
  DONE: 'task_alt',
  EXPIRED: 'timer_off'
}

@Component({
  selector: 'portal-notice-card',
  templateUrl: './notice-card.component.html',
  styleUrl: './notice-card.component.scss',
  imports: [MatIcon, TranslatePipe, NoticePriceComponent],
  changeDetection: ChangeDetectionStrategy.Eager,
  host: { '[class.is-offer]': 'offer()', '[class.is-selected]': 'selected()' }
})
export class NoticeCardComponent {
  notice = input.required<Omit<NoticeChangeRequest, 'siteId'>>()
  created = input<string>()
  status = input<NoticeStatus>()
  selected = input(false)

  readonly offer = computed(() => this.notice().kind === 'OFFER')
  readonly icon = computed(() => getCategoryIcon(this.notice().category))
  readonly age = computed(() => getAge(this.created() ?? new Date().toISOString()))
  readonly statusIcon = computed(() => STATUS_ICONS[this.status() ?? 'PUBLISHED'])
}
