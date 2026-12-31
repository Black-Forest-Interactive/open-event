import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { AccountService } from '@open-event/admin'
import { Account } from '@open-event/core'
import { LoadingBarComponent, toPromise } from '@open-event/shared'

@Component({
  selector: 'admin-account-details-events',
  templateUrl: './account-details-events.component.html',
  imports: [DatePipe, MatButton, MatIcon, MatPaginator, RouterLink, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountDetailsEventsComponent {
  private service = inject(AccountService)

  readonly data = input.required<Account>()
  readonly size = signal(25)
  readonly page = linkedSignal({ source: () => this.data().id, computation: () => 0 })

  private eventsResource = resource({
    params: () => ({ id: this.data().id, page: this.page(), size: this.size() }),
    loader: ({ params, abortSignal }) => toPromise(this.service.getEvents(params.id, params.page, params.size), abortSignal)
  })
  private result = computed(() => (this.eventsResource.hasValue() ? this.eventsResource.value() : undefined))

  readonly events = computed(() => this.result()?.content ?? [])
  readonly totalSize = computed(() => this.result()?.totalSize ?? 0)
  readonly loading = this.eventsResource.isLoading
  readonly failed = computed(() => !!this.eventsResource.error())

  handlePageChange(event: PageEvent) {
    this.page.set(event.pageIndex)
    this.size.set(event.pageSize)
  }
}
