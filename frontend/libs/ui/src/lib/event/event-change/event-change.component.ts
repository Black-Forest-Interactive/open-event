import { Component, computed, effect, inject, input, output, signal, ChangeDetectionStrategy } from '@angular/core'

import { MatCardModule } from '@angular/material/card'
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms'
import { TranslateService } from '@ngx-translate/core'
import {
  AddressChangeRequest,
  AddressReadAPI,
  AudienceReadAPI,
  CategoryReadAPI,
  Event,
  EventChange,
  EventChangeRequest,
  EventContact,
  EventInfo,
  EventReadAPI,
  EventVenueInfo,
  EventVenueReadAPI,
  RegistrationChangeRequest
} from '@open-event/core'
import { MatIconModule } from '@angular/material/icon'
import { MatButtonModule } from '@angular/material/button'
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner'
import { DateTime } from 'luxon'
import { catchError, forkJoin, of } from 'rxjs'
import { LoadingBarComponent } from '@open-event/shared'
import { HotToastService } from '@ngxpert/hot-toast'
import { EventChangeSingleComponent } from '../event-change-single/event-change-single.component'
import { toEventVenueChangeRequest, toLocationChangeRequest } from '../event-change-location/event-change-location.model'
import { toTicketSettings } from '../event-change-registration/ticket-settings.model'
import { toContactChangeRequest } from '../event-change-contact/event-change-contact.component'

@Component({
  selector: 'lib-event-change',
  imports: [MatCardModule, MatIconModule, MatButtonModule, MatProgressSpinnerModule, ReactiveFormsModule, LoadingBarComponent, EventChangeSingleComponent],
  templateUrl: './event-change.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-change.component.scss'
})
export class EventChangeComponent {
  event = input<Event>()
  info = signal<EventInfo | undefined>(undefined)
  contact = signal<EventContact | null>(null)
  assignedVenue = signal<EventVenueInfo | null>(null)
  submitLabel = input<string>('action.submit')
  request = output<EventChange>()
  cancelled = output<boolean>()

  hiddenFields: string[] = ['iconUrl', 'imageUrl', 'endDate', 'interestedAllowed']

  loading: boolean = false

  addressReadAPI = input.required<AddressReadAPI>()
  categoryReadAPI = input.required<CategoryReadAPI>()
  audienceReadAPI = input.required<AudienceReadAPI>()
  eventReadAPI = input.required<EventReadAPI>()
  venueReadAPI = input<EventVenueReadAPI>()
  /** contact fields are only shown, if the api is able to provide the stored contact (portal) */
  contactEnabled = computed(() => typeof this.eventReadAPI().getEventContact === 'function')

  fg: FormGroup

  private translateService = inject(TranslateService)
  private toast = inject(HotToastService)

  constructor() {
    const fb = inject(FormBuilder)

    this.fg = fb.group({})

    effect(() => {
      const event = this.event()
      if (event) this.loadEventInfo(event)
    })
  }

  submit() {
    if (!this.fg.valid) return
    const value = this.fg.value
    const request = this.createRequest(value, this.isEndHidden())

    if (!request) return
    this.loading = true
    this.saveNewAddress(value.location)
    this.request.emit({ request, venue: toEventVenueChangeRequest(value.location, value.registration), assigned: this.assignedVenue() })
  }

  finishLoading() {
    this.loading = false
  }

  private saveNewAddress(location: any) {
    if (location.addressMode !== 'new' || !location.saveAddress) return
    const request = new AddressChangeRequest(location.street, location.streetNumber, location.zip, location.city, location.country, location.additionalInfo, 0, 0)
    this.addressReadAPI()
      .createAddress?.(request)
      .subscribe({
        next: () => this.translateService.get('address.message.saved').subscribe((t) => this.toast.success(t)),
        error: () => this.translateService.get('address.message.error').subscribe((t) => this.toast.error(t))
      })
  }

  private isEndHidden() {
    return this.hiddenFields.find((f) => f === 'endDate') != null
  }

  private createRequest(value: any, endHidden: boolean): EventChangeRequest | undefined {
    const start = this.createDateTime(value.general.startTime, value.general.startDate)
    const end = endHidden ? this.createDateTime(value.general.endTime, value.general.startDate) : this.createDateTime(value.general.endTime, value.general.endDate)
    if (!start || !end) return undefined

    const location = toLocationChangeRequest(value.location)
    const registration = new RegistrationChangeRequest(value.registration.maxGuestAmount, value.registration.interestedAllowed, value.registration.ticketsEnabled, toTicketSettings(value.registration))

    return new EventChangeRequest(
      start.toFormat("yyyy-MM-dd'T'HH:mm:ss"),
      end.toFormat("yyyy-MM-dd'T'HH:mm:ss"),
      value.general.title,
      value.general.shortText,
      value.general.longText,
      value.general.imageUrl,
      value.general.iconUrl,
      value.registration.categories ?? [],
      value.registration.audiences ?? [],
      location,
      registration,
      'ACTIVE',
      true,
      value.registration.shared,
      value.registration.tags ?? [],
      toContactChangeRequest(value.contact)
    )
  }

  private createDateTime(timeStr: string, date: DateTime): DateTime | undefined {
    const time = timeStr.split(':')
    if (time.length == 2 && date.isValid) {
      date = date.set({ hour: parseInt(time[0]), minute: parseInt(time[1]) })
      return date
    }
    return undefined
  }

  private loadEventInfo(event: Event) {
    this.loading = true
    const api = this.eventReadAPI()
    forkJoin({
      info: api.getEventInfo(event.id),
      contact: api.getEventContact ? api.getEventContact(event.id).pipe(catchError(() => of(null))) : of(null),
      venue:
        this.venueReadAPI()
          ?.getEventVenue(event.id)
          .pipe(catchError(() => of(null))) ?? of(null)
    }).subscribe({
      next: (value) => {
        this.info.set(value.info)
        this.contact.set(value.contact)
        this.assignedVenue.set(value.venue)
      },
      complete: () => (this.loading = false),
      error: () => (this.loading = false)
    })
  }
}
