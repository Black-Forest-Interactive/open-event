import { ChangeDetectionStrategy, Component, computed, effect, inject, input, resource, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteService } from '@open-event/admin'
import { Room, Venue, VENUE_STATUS, VenueChangeRequest, VenueStatus } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { map } from 'rxjs'
import { getErrorKey } from '../site-error'
import { SiteLayoutListComponent } from '../site-layout-list/site-layout-list.component'
import { SiteRoomGroupComponent } from '../site-room-group/site-room-group.component'

@Component({
  selector: 'admin-site-venue',
  templateUrl: './site-venue.component.html',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatIcon, MatInput, MatSelectModule, TranslatePipe, SiteLayoutListComponent, SiteRoomGroupComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteVenueComponent {
  private service = inject(SiteService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder).nonNullable

  readonly siteId = input.required<number>()
  readonly room = input.required<Room>()

  private params = computed(() => ({ siteId: this.siteId(), roomId: this.room().id }))
  private dataResource = resource({
    params: this.params,
    loader: (p) => toPromise(this.service.getVenues(p.params.siteId).pipe(map((venues) => venues.find((v) => v.roomId === p.params.roomId) ?? null)), p.abortSignal)
  })

  readonly loading = this.dataResource.isLoading
  readonly failed = computed(() => !!this.dataResource.error())
  readonly venue = computed<Venue | null>(() => (this.dataResource.hasValue() ? (this.dataResource.value() ?? null) : null))
  readonly statuses = VENUE_STATUS
  readonly fg = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    description: [''],
    status: ['ACTIVE' as VenueStatus]
  })
  readonly creating = signal(false)
  readonly confirming = signal(false)
  readonly usage = signal(0)
  readonly processing = signal(false)

  constructor() {
    effect(() => {
      const venue = this.venue()
      this.fg.reset({ name: venue?.name ?? this.room().name, description: venue?.description ?? '', status: venue?.status ?? 'ACTIVE' })
    })
  }

  confirmDelete() {
    if (this.processing()) return
    this.processing.set(true)
    this.service.getVenueUsage(this.siteId(), this.room().id).subscribe({
      next: ({ events }) => {
        this.processing.set(false)
        this.usage.set(events)
        this.confirming.set(true)
      },
      error: () => this.fail('site.venue.message.deleteFailed')
    })
  }

  save() {
    if (this.processing()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const value = this.fg.getRawValue()
    this.processing.set(true)
    this.service.updateVenue(this.siteId(), this.room().id, new VenueChangeRequest(value.name.trim(), value.description.trim(), value.status)).subscribe({
      next: (venue) => this.finish(venue, 'site.venue.message.saved'),
      error: (error) => this.fail(getErrorKey(error, 'site.venue.message.saveFailed'))
    })
  }

  delete() {
    if (this.processing()) return
    this.processing.set(true)
    this.service.deleteVenue(this.siteId(), this.room().id).subscribe({
      next: () => this.finish(null, 'site.venue.message.deleted'),
      error: (error) => this.fail(getErrorKey(error, 'site.venue.message.deleteFailed'))
    })
  }

  reload() {
    this.dataResource.reload()
  }

  private finish(venue: Venue | null, key: string) {
    this.processing.set(false)
    this.creating.set(false)
    this.confirming.set(false)
    this.dataResource.set(venue)
    this.toast.success(this.translate.instant(key))
  }

  private fail(key: string) {
    this.processing.set(false)
    this.toast.error(this.translate.instant(key))
  }
}
