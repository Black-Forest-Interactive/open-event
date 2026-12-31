import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./notice-board/notice-board.component').then((m) => m.NoticeBoardComponent)
  },
  {
    path: 'own',
    loadComponent: () => import('./notice-board/notice-board.component').then((m) => m.NoticeBoardComponent),
    data: { own: true }
  },
  {
    path: 'create',
    loadComponent: () => import('./notice-form/notice-form.component').then((m) => m.NoticeFormComponent)
  },
  {
    path: 'edit/:id',
    loadComponent: () => import('./notice-form/notice-form.component').then((m) => m.NoticeFormComponent)
  },
  {
    path: 'requests',
    loadComponent: () => import('./notice-requests/notice-requests.component').then((m) => m.NoticeRequestsComponent)
  }
]
