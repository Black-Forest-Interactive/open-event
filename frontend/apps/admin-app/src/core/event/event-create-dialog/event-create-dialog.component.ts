import { Component, inject, ChangeDetectionStrategy } from '@angular/core'
import { Account, AccountSearchEntry, EventChangeRequest } from '@open-event/core'
import { AccountService, AddressService, AudienceService, CategoryService, EventService, EventVenueService } from '@open-event/admin'
import { MAT_DIALOG_DATA, MatDialogContent, MatDialogRef } from '@angular/material/dialog'
import { TranslatePipe } from '@ngx-translate/core'
import { EventCreateComponent } from '@open-event/ui'

@Component({
  selector: 'admin-event-create-dialog',
  imports: [MatDialogContent, TranslatePipe, EventCreateComponent],
  templateUrl: './event-create-dialog.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-create-dialog.component.scss'
})
export class EventCreateDialogComponent {
  dialogRef = inject<MatDialogRef<EventCreateDialogComponent>>(MatDialogRef)
  data: Account | AccountSearchEntry = inject(MAT_DIALOG_DATA)
  private accountService = inject(AccountService)
  private eventService = inject(EventService)
  private addressService = inject(AddressService)
  private categoryService = inject(CategoryService)
  private audienceService = inject(AudienceService)

  readonly venueAPI = inject(EventVenueService).forOwner(this.data.id)

  addressReadAPI = {
    getAllAddresses: (page: number, size: number) => this.accountService.getAddress(this.data.id, page, size),
    getAddress: (id: number) => this.addressService.getAddress(id)
  }

  categoryReadAPI = {
    getAllCategories: (page: number, size: number) => this.categoryService.getAllCategories(page, size),
    getCategory: (id: number) => this.categoryService.getCategory(id)
  }

  audienceReadAPI = {
    getAllAudiences: (page: number, size: number) => this.audienceService.getAllAudiences(page, size),
    getAudience: (id: number) => this.audienceService.getAudience(id)
  }

  eventReadAPI = {
    getEvent: (id: number) => this.eventService.getEvent(id),
    getEventInfo: (id: number) => this.eventService.getEventInfo(id),
    create: (request: EventChangeRequest) => this.accountService.createEvent(this.data.id, request)
  }

  onCancelClick(): void {
    this.dialogRef.close(false)
  }

  onCreated(): void {
    this.dialogRef.close(true)
  }
}
