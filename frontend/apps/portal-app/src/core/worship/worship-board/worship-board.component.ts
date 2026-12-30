import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { WorshipEntryInfo, WorshipService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { DateTime } from 'luxon'
import { getPast, getUpcoming, PAST_DAYS } from '../worship.util'

@Component({
  selector: 'portal-worship-board',
  templateUrl: './worship-board.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class WorshipBoardComponent {
  private service = inject(WorshipService)
  private now = DateTime.now()
  private today = this.now.toISODate()

  private serviceResource = resource({
    loader: (p) => toPromise(this.service.getServices(this.now.minus({ days: PAST_DAYS }).toISODate()), p.abortSignal)
  })
  private siteResource = resource({
    loader: (p) => toPromise(this.service.getSites(), p.abortSignal)
  })

  readonly showPast = signal(false)
  readonly sites = computed(() => (this.siteResource.hasValue() ? this.siteResource.value() : []))
  readonly canManage = computed(() => this.sites().some((s) => s.canManage))
  readonly loading = computed(() => this.serviceResource.isLoading() || this.siteResource.isLoading())
  readonly failed = computed(() => !!this.serviceResource.error() || !!this.siteResource.error())
  readonly entries = computed(() => {
    const services = this.serviceResource.hasValue() ? this.serviceResource.value() : []
    return this.showPast() ? getPast(services, this.today) : getUpcoming(services, this.today)
  })

  getSiteName(entry: WorshipEntryInfo): string {
    return this.sites().length > 1 ? (this.sites().find((s) => s.id === entry.siteId)?.name ?? '') : ''
  }

  reload() {
    this.serviceResource.reload()
    this.siteResource.reload()
  }
}
