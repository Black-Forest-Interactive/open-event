import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./kids-board/kids-board.component').then((m) => m.KidsBoardComponent)
  },
  {
    path: 'details/:id',
    loadComponent: () => import('./kids-details/kids-details.component').then((m) => m.KidsDetailsComponent)
  },
  {
    path: 'plan/:id',
    loadComponent: () => import('./kids-plan/kids-plan.component').then((m) => m.KidsPlanComponent)
  },
  {
    path: 'poll/:id',
    loadComponent: () => import('./kids-poll/kids-poll.component').then((m) => m.KidsPollComponent)
  },
  {
    path: 'music/:siteId',
    loadComponent: () => import('./kids-music/kids-music.component').then((m) => m.KidsMusicComponent)
  },
  {
    path: 'edit/:id',
    loadComponent: () => import('./kids-edit/kids-edit.component').then((m) => m.KidsEditComponent)
  }
]
