import { Routes } from '@angular/router'

export const routes: Routes = [{ path: '', loadComponent: () => import('./module.component').then((m) => m.ModuleComponent) }]
