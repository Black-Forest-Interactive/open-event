import { Routes } from '@angular/router'

export const routes: Routes = [{ path: '', loadComponent: () => import('./site.component').then((m) => m.SiteComponent) }]
