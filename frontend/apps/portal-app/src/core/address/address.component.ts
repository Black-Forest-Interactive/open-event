import { Component, computed, DestroyRef, inject, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { LoadingBarComponent, toPromise, TourService } from '@open-event/shared'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatPaginator, PageEvent } from '@angular/material/paginator'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AddressService } from '@open-event/portal'
import { MatDialog } from '@angular/material/dialog'
import { Address } from '@open-event/core'
import { DashboardService } from '../../shared/dashboard/dashboard.service'
import { AddressChangeDialogComponent } from './address-change-dialog/address-change-dialog.component'
import { AddressDeleteDialogComponent } from './address-delete-dialog/address-delete-dialog.component'
import { addressTour } from './address.tour'

@Component({
  selector: 'portal-address',
  imports: [LoadingBarComponent, MatButton, MatIcon, MatIconButton, MatPaginator, TranslatePipe],
  templateUrl: './address.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './address.component.scss'
})
export class AddressComponent {
  private service = inject(AddressService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private dashboardService = inject(DashboardService)
  readonly importable = computed(() => this.dashboardService.isModuleActive('event'))
  private page = signal(0)
  private size = signal(20)

  private criteria = computed(() => ({ page: this.page(), size: this.size() }))

  private addressResource = resource({
    params: this.criteria,
    loader: (p) => toPromise(this.service.getAddresses(p.params.page, p.params.size), p.abortSignal)
  })

  readonly address = computed(() => this.addressResource.value()?.content ?? [])
  readonly totalSize = computed(() => this.addressResource.value()?.totalSize ?? 0)
  readonly pageIndex = computed(() => this.addressResource.value()?.pageable.number ?? 0)
  readonly pageSize = computed(() => this.addressResource.value()?.pageable.size ?? 20)
  readonly loading = this.addressResource.isLoading
  private tourService = inject(TourService)
  private destroyRef = inject(DestroyRef)

  constructor() {
    this.tourService.register(addressTour, () => !this.loading())
    this.destroyRef.onDestroy(() => this.tourService.unregister(addressTour.id))
  }

  import() {
    this.service.importAddress().subscribe({ next: () => this.addressResource.reload() })
  }

  create() {
    this.dialog
      .open(AddressChangeDialogComponent, { width: '480px', data: undefined })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return
        this.service.createAddress(result.request).subscribe({
          next: (created) => {
            if (result.makeDefault) this.service.setDefault(created.id).subscribe({ next: () => this.addressResource.reload() })
            else this.addressResource.reload()
          },
          error: () => this.showError()
        })
      })
  }

  edit(a: Address) {
    this.dialog
      .open(AddressChangeDialogComponent, { width: '480px', data: a })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return
        this.service.updateAddress(a.id, result.request).subscribe({
          next: () => {
            if (result.makeDefault) this.service.setDefault(a.id).subscribe({ next: () => this.addressResource.reload() })
            else this.addressResource.reload()
          },
          error: () => this.showError()
        })
      })
  }

  delete(a: Address) {
    this.dialog
      .open(AddressDeleteDialogComponent, { width: '480px', data: a })
      .afterClosed()
      .subscribe((result) => {
        if (result) this.service.deleteAddress(a.id).subscribe({ next: () => this.addressResource.reload() })
      })
  }

  private showError() {
    this.translate.get('address.message.error').subscribe((msg) => this.toast.error(msg))
  }

  setDefault(a: Address) {
    this.service.setDefault(a.id).subscribe({ next: () => this.addressResource.reload() })
  }

  handlePageChange(event: PageEvent) {
    this.page.set(event.pageIndex)
    this.size.set(event.pageSize)
  }
}
