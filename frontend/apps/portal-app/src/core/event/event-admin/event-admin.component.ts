import { Component, computed, inject, resource, ChangeDetectionStrategy } from '@angular/core'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { DatePipe, Location } from '@angular/common'
import { MatIcon } from '@angular/material/icon'
import { EventActionExportComponent } from '../event-action-export/event-action-export.component'
import { RegistrationModerationComponent } from '../../registration/registration-moderation/registration-moderation.component'
import { MatButton, MatIconButton } from '@angular/material/button'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { EventService } from '@open-event/portal'
import { toSignal } from '@angular/core/rxjs-interop'
import { map } from 'rxjs/operators'
import { TranslatePipe } from '@ngx-translate/core'

@Component({
  selector: 'portal-event-admin',
  templateUrl: './event-admin.component.html',
  styleUrl: './event-admin.component.scss',
  imports: [DatePipe, MatIcon, EventActionExportComponent, RegistrationModerationComponent, MatButton, MatIconButton, RouterLink, LoadingBarComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventAdminComponent {
  readonly event = computed(() => this.info()?.event)
  readonly registration = computed(() => this.info()?.registration)
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private service = inject(EventService)
  private eventId = toSignal(
    this.route.paramMap.pipe(
      map((p) => {
        const id = p.get('id')
        return id ? +id : undefined
      })
    )
  )
  private infoResource = resource({
    params: this.eventId,
    loader: (p) => (p.params ? toPromise(this.service.getEventInfo(p.params), p.abortSignal) : Promise.resolve(undefined))
  })
  readonly info = computed(() => this.infoResource.value())
  readonly reloading = this.infoResource.isLoading

  back() {
    this.location.back()
  }
}
