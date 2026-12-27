import { inject } from '@angular/core'
import { CanActivateFn, Router } from '@angular/router'
import { DashboardService } from './dashboard.service'

export const canActivateModule: CanActivateFn = async (route) => {
  const dashboardService = inject(DashboardService)
  const router = inject(Router)
  await dashboardService.waitForMenu()
  return dashboardService.isModuleActive(route.data['module']) || router.parseUrl('/not-found')
}
