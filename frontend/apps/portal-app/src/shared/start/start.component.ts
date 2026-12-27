import { ChangeDetectionStrategy, Component, effect, inject } from '@angular/core'
import { Router } from '@angular/router'
import { DashboardService } from '../dashboard/dashboard.service'

@Component({
  selector: 'portal-start',
  template: '',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class StartComponent {
  private dashboardService = inject(DashboardService)
  private router = inject(Router)

  constructor() {
    effect(() => {
      const url = this.dashboardService.startUrl()
      if (url) this.router.navigateByUrl(url, { replaceUrl: true }).then()
    })
  }
}
