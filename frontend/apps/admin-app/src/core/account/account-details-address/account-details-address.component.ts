import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AccountService, AddressService } from '@open-event/admin'
import { Account, Address, AddressChangeRequest } from '@open-event/core'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AddressChangeComponent } from '@open-event/ui'
import { Observable } from 'rxjs'
import { ConfirmService } from '../../../shared/confirm.service'

@Component({
  selector: 'admin-account-details-address',
  templateUrl: './account-details-address.component.html',
  imports: [MatButton, MatIconButton, MatIcon, MatPaginator, TranslatePipe, LoadingBarComponent, AddressChangeComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountDetailsAddressComponent {
  private service = inject(AccountService)
  private addressService = inject(AddressService)
  private confirm = inject(ConfirmService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly data = input.required<Account>()
  readonly size = signal(25)
  readonly page = linkedSignal({ source: () => this.data().id, computation: () => 0 })
  readonly forms = signal<{ address?: Address }[]>([])
  readonly processing = signal(false)

  private addressResource = resource({
    params: () => ({ id: this.data().id, page: this.page(), size: this.size() }),
    loader: ({ params, abortSignal }) => toPromise(this.service.getAddress(params.id, params.page, params.size), abortSignal)
  })
  private result = computed(() => (this.addressResource.hasValue() ? this.addressResource.value() : undefined))

  readonly addresses = computed(() => this.result()?.content ?? [])
  readonly totalSize = computed(() => this.result()?.totalSize ?? 0)
  readonly loaded = computed(() => !!this.result())
  readonly loading = this.addressResource.isLoading
  readonly failed = computed(() => !!this.addressResource.error())

  handlePageChange(event: PageEvent) {
    this.page.set(event.pageIndex)
    this.size.set(event.pageSize)
  }

  open(address?: Address) {
    this.forms.set([{ address }])
  }

  save(address: Address | undefined, request: AddressChangeRequest) {
    this.run(address ? this.addressService.updateAddress(address.id, request) : this.service.createAddress(this.data().id, request))
  }

  importAddress() {
    this.run(this.service.importAddress(this.data().id))
  }

  delete(address: Address) {
    const details = [`${address.street} ${address.streetNumber}`, `${address.zip} ${address.city}`]
    this.confirm
      .run({ title: 'address.dialog.delete.title', text: 'address.dialog.delete.question', details }, () => this.addressService.deleteAddress(address.id))
      .subscribe(() => {
        this.forms.set([])
        this.addressResource.reload()
      })
  }

  private run(action: Observable<unknown>) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: () => {
        this.processing.set(false)
        this.forms.set([])
        this.addressResource.reload()
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('address.message.error'))
      }
    })
  }
}
