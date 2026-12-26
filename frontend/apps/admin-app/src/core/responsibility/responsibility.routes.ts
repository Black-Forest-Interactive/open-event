import { Routes } from '@angular/router'

export const routes: Routes = [{ path: '', loadComponent: () => import('./responsibility.component').then((m) => m.ResponsibilityComponent) }]
