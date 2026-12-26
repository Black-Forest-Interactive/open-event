import { Routes } from '@angular/router'

export const routes: Routes = [{ path: '', loadComponent: () => import('./area.component').then((m) => m.AreaComponent) }]
