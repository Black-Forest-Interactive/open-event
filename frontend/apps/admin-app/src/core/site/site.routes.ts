import { CanDeactivateFn, Routes } from '@angular/router'
import type { SiteLayoutComponent } from './site-layout/site-layout.component'

const canLeave: CanDeactivateFn<SiteLayoutComponent> = (component) => component.canLeave()

export const routes: Routes = [
  { path: '', loadComponent: () => import('./site.component').then((m) => m.SiteComponent) },
  { path: ':siteId/room/:roomId/layout/:id', loadComponent: () => import('./site-layout/site-layout.component').then((m) => m.SiteLayoutComponent), canDeactivate: [canLeave] }
]
