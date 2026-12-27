import { Component, computed, inject, resource, viewChild, ChangeDetectionStrategy } from '@angular/core'
import {
  Address,
  AddressChangeRequest,
  AddressReadAPI,
  Audience,
  AudienceReadAPI,
  Category,
  CategoryReadAPI,
  Event,
  EventChange,
  EventChangeRequest,
  EventContact,
  EventInfo,
  EventReadAPI,
  EventVenueReadAPI
} from '@open-event/core'
import { EventChangeComponent } from '@open-event/ui'
import { LoadingBarComponent, Page, toPromise } from '@open-event/shared'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { AddressService, AudienceService, CategoryService, EventService } from '@open-event/portal'
import { HotToastService } from '@ngxpert/hot-toast'
import { ActivatedRoute, Router } from '@angular/router'
import { Location } from '@angular/common'
import { Observable } from 'rxjs'
import { map } from 'rxjs/operators'
import { MatIcon } from '@angular/material/icon'
import { MatIconButton } from '@angular/material/button'
import { toSignal } from '@angular/core/rxjs-interop'
import { EventVenueService } from '../event-venue.service'

@Component({
  selector: 'portal-event-copy',
  imports: [EventChangeComponent, LoadingBarComponent, MatIcon, MatIconButton, TranslatePipe],
  templateUrl: './event-copy.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-copy.component.scss'
})
export class EventCopyComponent implements AddressReadAPI, AudienceReadAPI, CategoryReadAPI, EventReadAPI {
  private service = inject(EventService)
  private venueService = inject(EventVenueService)
  private addressService = inject(AddressService)
  private categoryService = inject(CategoryService)
  private audienceService = inject(AudienceService)
  private translationService = inject(TranslateService)
  private toastService = inject(HotToastService)
  private router = inject(Router)
  private route = inject(ActivatedRoute)
  private location = inject(Location)

  private eventId = toSignal(
    this.route.paramMap.pipe(
      map((p) => {
        const id = p.get('id')
        return id ? +id : undefined
      })
    )
  )

  private eventResource = resource({
    params: this.eventId,
    loader: (p) => (p.params ? toPromise(this.service.getEvent(p.params), p.abortSignal) : Promise.resolve(undefined))
  })

  private form = viewChild(EventChangeComponent)
  readonly event = computed(() => this.eventResource.value())
  readonly reloading = this.eventResource.isLoading

  readonly venueReadAPI: EventVenueReadAPI = {
    getVenueOptions: () => this.venueService.getVenueOptions(),
    getEventVenue: (id) => this.venueService.getSelectableEventVenue(id)
  }

  getAllAddresses(page: number, size: number): Observable<Page<Address>> {
    return this.addressService.getAddresses(page, size)
  }
  getAddress(id: number): Observable<Address> {
    return this.addressService.getAddress(id)
  }
  createAddress(request: AddressChangeRequest): Observable<Address> {
    return this.addressService.createAddress(request)
  }
  getAllCategories(page: number, size: number): Observable<Page<Category>> {
    return this.categoryService.getCategories(page, size)
  }
  getCategory(id: number): Observable<Category> {
    return this.categoryService.getCategory(id)
  }
  getAllAudiences(page: number, size: number): Observable<Page<Audience>> {
    return this.audienceService.getAudiences(page, size)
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

  getEventContact(id: number): Observable<EventContact | null> {
    return this.service.getEventContact(id)
  }

  create(request: EventChangeRequest): Observable<Event> {
    return this.service.create(request)
  }

  cancel() {
    this.location.back()
  }

  handleRequest(change: EventChange) {
    if (!this.event()) return
    this.venueService.create(change).subscribe({
      next: (event) => {
        this.translationService.get('event.message.copy.succeed').subscribe((msg) => {
          this.toastService.success(msg)
          this.router.navigate(['/event/details/' + event.id]).then()
        })
      },
      error: (error) => {
        this.form()?.finishLoading()
        this.translationService.get(this.venueService.getErrorKey(error, 'event.message.copy.failed')).subscribe((msg) => this.toastService.error(msg))
      }
    })
  }
}
