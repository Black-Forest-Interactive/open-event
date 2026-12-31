import { ChangeDetectionStrategy, Component, computed, inject, resource } from '@angular/core'
import { Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AccountService, AddressService, AudienceService, CategoryService, EventService, EventVenueService } from '@open-event/admin'
import { AddressReadAPI, Event, EventChange } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { EventChangeComponent, EventVenueChangeService } from '@open-event/ui'
import { map } from 'rxjs'
import { BoardComponent } from '../../../shared/board/board.component'

@Component({
  selector: 'admin-event-editor',
  templateUrl: './event-editor.component.html',
  imports: [TranslatePipe, BoardComponent, EventChangeComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventEditorComponent {
  private accountService = inject(AccountService)
  private addressService = inject(AddressService)
  private venueService = inject(EventVenueService)
  private changeService = inject(EventVenueChangeService)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private params = toSignal(inject(ActivatedRoute).paramMap)

  readonly eventService = inject(EventService)
  readonly categoryService = inject(CategoryService)
  readonly audienceService = inject(AudienceService)

  readonly eventId = computed(() => Number(this.params()?.get('id')))
  private accountId = computed(() => Number(this.params()?.get('accountId')))

  private contextResource = resource({
    params: () => ({ eventId: this.eventId(), accountId: this.accountId() }),
    loader: ({ params, abortSignal }) =>
      toPromise(
        params.eventId
          ? this.eventService.getEvent(params.eventId).pipe(map((event) => this.getContext(event.owner.id, `${event.owner.firstName} ${event.owner.lastName}`, event)))
          : this.accountService.getProfile(params.accountId).pipe(map((profile) => this.getContext(params.accountId, `${profile.firstName} ${profile.lastName}`))),
        abortSignal
      )
  })
  readonly context = computed(() => (this.contextResource.hasValue() ? this.contextResource.value() : undefined))
  readonly loading = this.contextResource.isLoading
  readonly failed = computed(() => !!this.contextResource.error())

  readonly addressReadAPI: AddressReadAPI = {
    getAllAddresses: (page, size) => this.accountService.getAddress(this.context()?.ownerId ?? 0, page, size),
    getAddress: (id) => this.addressService.getAddress(id)
  }

  close() {
    this.location.back()
  }

  save(change: EventChange, component: EventChangeComponent) {
    const context = this.context()
    if (!context) return
    const id = this.eventId()
    const saved$ = id ? this.changeService.update(context.venueAPI, id, change) : this.changeService.create(context.venueAPI, change)
    saved$.subscribe({
      next: () => {
        this.toast.success(this.translate.instant(id ? 'event.message.change.succeed' : 'event.message.create.succeed'))
        this.close()
      },
      error: (error) => {
        this.toast.error(this.translate.instant(this.changeService.getErrorKey(error, id ? 'event.message.change.failed' : 'event.message.create.failed')))
        component.finishLoading()
      }
    })
  }

  private getContext(ownerId: number, owner: string, event?: Event) {
    return { ownerId, owner, event, venueAPI: this.venueService.forOwner(ownerId) }
  }
}
