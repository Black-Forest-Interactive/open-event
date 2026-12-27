import { ChangeDetectionStrategy, Component, computed, inject, resource, viewChild } from '@angular/core'
import { Location } from '@angular/common'
import { HttpErrorResponse } from '@angular/common/http'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { map } from 'rxjs'
import { RoomService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { RoomBookingComponent } from '../room-booking/room-booking.component'
import { RoomFactsComponent } from '../room-facts/room-facts.component'
import { getRoomIcon } from '../room-icon.util'
import { RoomOccupancyComponent } from '../room-occupancy/room-occupancy.component'

@Component({
  selector: 'portal-room-details',
  templateUrl: './room-details.component.html',
  imports: [RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, RoomBookingComponent, RoomFactsComponent, RoomOccupancyComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomDetailsComponent {
  private service = inject(RoomService)
  private route = inject(ActivatedRoute)
  private location = inject(Location)

  private roomId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private roomResource = resource({
    params: this.roomId,
    loader: (p) => toPromise(this.service.getRoom(p.params), p.abortSignal)
  })

  private booking = viewChild(RoomBookingComponent)

  readonly getRoomIcon = getRoomIcon
  readonly room = computed(() => (this.roomResource.hasValue() ? this.roomResource.value() : undefined))
  readonly reloading = this.roomResource.isLoading
  readonly notFound = computed(() => {
    const error = this.roomResource.error()
    return !this.roomId() || (error instanceof HttpErrorResponse ? error : (error?.cause as HttpErrorResponse | undefined))?.status === 404
  })

  goBack() {
    this.location.back()
  }

  refreshBooking() {
    this.booking()?.refresh()
  }

  reload() {
    this.roomResource.reload()
  }
}
