import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, resource } from '@angular/core'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { KidsMusicSiteInfo, KidsService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { DateTime } from 'luxon'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'
import { KidsStaffingComponent } from '../kids-staffing/kids-staffing.component'
import { findGap } from '../kids-staffing.util'

@Component({
  selector: 'portal-kids-board',
  templateUrl: './kids-board.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIcon, TranslatePipe, LoadingBarComponent, KidsStaffingComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsBoardComponent {
  private service = inject(KidsService)
  private dashboardService = inject(DashboardService)

  private groupResource = resource({ loader: (p) => toPromise(this.service.getGroups(), p.abortSignal) })
  readonly groups = computed(() => (this.groupResource.hasValue() ? this.groupResource.value() : []))
  private staffingResource = resource({ loader: (p) => toPromise(this.service.getStaffing(), p.abortSignal) })
  readonly staffing = computed(() => (this.staffingResource.hasValue() ? this.staffingResource.value() : []))
  readonly staffingFailed = computed(() => !!this.staffingResource.error())
  private musicResource = resource({ loader: (p) => this.loadMusicSites(p.abortSignal) })
  readonly musicSites = computed(() => (this.musicResource.hasValue() ? this.musicResource.value() : []))
  readonly gap = computed(() => findGap(this.staffing(), this.groups(), DateTime.now()))
  readonly canAssign = computed(() => !!this.groups().find((g) => g.groupId === this.gap()?.entry?.groupId)?.canManage)
  readonly loading = computed(() => this.groupResource.isLoading() || this.staffingResource.isLoading())
  readonly error = this.groupResource.error

  reload() {
    this.groupResource.reload()
    this.staffingResource.reload()
    this.musicResource.reload()
  }

  private async loadMusicSites(signal: AbortSignal): Promise<KidsMusicSiteInfo[]> {
    await this.dashboardService.waitForMenu()
    return this.dashboardService.isModuleActive('site') ? toPromise(this.service.getMusicSites(), signal) : []
  }
}
