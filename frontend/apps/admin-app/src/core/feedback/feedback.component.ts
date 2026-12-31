import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { TranslatePipe } from '@ngx-translate/core'
import { FeedbackService } from '@open-event/admin'
import { toPromise } from '@open-event/shared'
import { BoardComponent } from '../../shared/board/board.component'
import { FeedbackCardComponent } from './feedback-card/feedback-card.component'

@Component({
  selector: 'admin-feedback',
  templateUrl: './feedback.component.html',
  imports: [DatePipe, MatButton, MatIcon, MatPaginator, TranslatePipe, BoardComponent, FeedbackCardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class FeedbackComponent {
  private service = inject(FeedbackService)

  readonly page = signal(0)
  readonly size = signal(25)

  private dataResource = resource({
    params: () => ({ page: this.page(), size: this.size() }),
    loader: ({ params, abortSignal }) => toPromise(this.service.getAllFeedbacks(params.page, params.size), abortSignal)
  })
  private result = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))

  readonly reloading = this.dataResource.isLoading
  readonly failed = computed(() => !!this.dataResource.error())
  readonly entries = computed(() => this.result()?.content ?? [])
  readonly totalSize = computed(() => this.result()?.totalSize ?? 0)
  readonly opened = linkedSignal<number, number | undefined>({ source: this.page, computation: () => undefined })
  readonly current = computed(() => this.entries().find((entry) => entry.id === this.opened()) ?? this.entries()[0])

  reload() {
    this.dataResource.reload()
  }

  handlePageChange(event: PageEvent) {
    this.page.set(event.pageIndex)
    this.size.set(event.pageSize)
  }
}
