import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./worship-board/worship-board.component').then((m) => m.WorshipBoardComponent)
  },
  {
    path: 'create',
    loadComponent: () => import('./worship-edit/worship-edit.component').then((m) => m.WorshipEditComponent)
  },
  {
    path: 'edit/:id',
    loadComponent: () => import('./worship-edit/worship-edit.component').then((m) => m.WorshipEditComponent)
  },
  {
    path: 'settings',
    loadComponent: () => import('./worship-settings/worship-settings.component').then((m) => m.WorshipSettingsComponent)
  },
  {
    path: ':id',
    loadComponent: () => import('../song/program/program.component').then((m) => m.ProgramComponent)
  }
]
