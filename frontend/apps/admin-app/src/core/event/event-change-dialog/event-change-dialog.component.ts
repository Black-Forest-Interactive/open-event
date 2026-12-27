import { Component, inject, ChangeDetectionStrategy } from '@angular/core'
import { AccountService, AddressService, AudienceService, CategoryService, EventService, EventVenueService } from '@open-event/admin'
import { MAT_DIALOG_DATA, MatDialogContent, MatDialogRef } from '@angular/material/dialog'
import { Address, AddressReadAPI, Audience, AudienceReadAPI, Category, CategoryReadAPI, Event, EventChange, EventChangeRequest, EventInfo, EventReadAPI } from '@open-event/core'
import { AccountDisplayNamePipe, EventChangeComponent, EventVenueChangeService } from '@open-event/ui'
import { Observable } from 'rxjs'
import { Page } from '@open-event/shared'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'

@Component({
  selector: 'admin-event-change-dialog',
  imports: [EventChangeComponent, MatDialogContent, TranslatePipe, AccountDisplayNamePipe],
  templateUrl: './event-change-dialog.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-change-dialog.component.scss'
})
export class EventChangeDialogComponent implements AddressReadAPI, AudienceReadAPI, CategoryReadAPI, EventReadAPI {
  dialogRef = inject<MatDialogRef<EventChangeDialogComponent>>(MatDialogRef)
  data = inject<Event>(MAT_DIALOG_DATA)
  private service = inject(EventService)
  private accountService = inject(AccountService)
  private addressService = inject(AddressService)
  private categoryService = inject(CategoryService)
  private audienceService = inject(AudienceService)
  private changeService = inject(EventVenueChangeService)
  private translate = inject(TranslateService)
  private toast = inject(HotToastService)
  readonly venueAPI = inject(EventVenueService).forOwner(this.data.owner.id)

  getAllAddresses(page: number, size: number): Observable<Page<Address>> {
    return this.accountService.getAddress(this.data.owner.id, page, size)
  }

  getAddress(id: number): Observable<Address> {
    return this.addressService.getAddress(id)
  }

  getAllCategories(page: number, size: number): Observable<Page<Category>> {
    return this.categoryService.getAllCategories(page, size)
  }

  getCategory(id: number): Observable<Category> {
    return this.categoryService.getCategory(id)
  }

  getAllAudiences(page: number, size: number): Observable<Page<Audience>> {
    return this.audienceService.getAllAudiences(page, size)
  }

  getAudience(id: number): Observable<Audience> {
    return this.audienceService.getAudience(id)
  }

  getEvent(id: number): Observable<Event> {
    return this.service.getEvent(id)
  }

  getEventInfo(id: number): Observable<EventInfo> {
    return this.service.getEventInfo(id)
  }
  create(request: EventChangeRequest): Observable<Event> {
    return this.service.create(request)
  }

  onCancelClick(): void {
    this.dialogRef.close(false)
  }

  handleRequest(change: EventChange, component: EventChangeComponent) {
    this.changeService.update(this.venueAPI, this.data.id, change).subscribe({
      next: () => this.dialogRef.close(true),
      error: (error) => {
        this.translate.get(this.changeService.getErrorKey(error, 'event.message.change.failed')).subscribe((msg) => this.toast.error(msg))
        component.finishLoading()
      }
    })
  }
}
