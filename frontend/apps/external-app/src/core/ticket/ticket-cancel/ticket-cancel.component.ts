import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { map } from 'rxjs'
import { PublicTicketBooking, PublicTicketCancelRequest, TicketService } from '@open-event/external'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { isNotFound } from '../../event/event-load-error/event-load-error.component'

@Component({
  selector: 'app-ticket-cancel',
  templateUrl: './ticket-cancel.component.html',
  imports: [DatePipe, MatButton, MatCheckbox, MatIcon, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class TicketCancelComponent {
  private service = inject(TicketService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private token = toSignal(inject(ActivatedRoute).paramMap.pipe(map((p) => p.get('token') ?? undefined)))

  private bookingResource = resource({
    params: this.token,
    loader: (p) => toPromise(this.service.getBooking(p.params), p.abortSignal)
  })

  readonly loading = this.bookingResource.isLoading
  readonly failed = computed(() => !!this.bookingResource.error())
  readonly notFound = computed(() => isNotFound(this.bookingResource.error()))
  readonly booking = linkedSignal<PublicTicketBooking | undefined>(() => (this.bookingResource.hasValue() ? this.bookingResource.value() : undefined))
  readonly tickets = computed(() => this.booking()?.tickets ?? [])
  readonly returnable = computed(() => this.tickets().filter((t) => !t.checkedIn))
  readonly open = computed(() => !!this.booking()?.cancelable && this.returnable().length > 0)
  readonly returned = signal(0)
  readonly selected = linkedSignal<number[]>(() => (this.returned() > 0 ? [] : this.returnable().map((t) => t.id)))
  readonly processing = signal(false)

  reload() {
    this.bookingResource.reload()
  }

  toggle(id: number) {
    this.selected.update((ids) => (ids.includes(id) ? ids.filter((i) => i !== id) : [...ids, id]))
  }

  cancel() {
    const token = this.token()
    const ids = this.selected()
    if (!token || ids.length === 0 || this.processing()) return
    this.processing.set(true)
    this.service.cancel(token, new PublicTicketCancelRequest(ids)).subscribe({
      next: (booking) => {
        this.returned.update((count) => count + ids.length)
        this.booking.set(booking)
        this.processing.set(false)
      },
      error: () => {
        this.translate.get('ticket.failed').subscribe((msg) => this.toast.error(msg))
        this.processing.set(false)
        this.reload()
      }
    })
  }
}
