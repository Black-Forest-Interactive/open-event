import { Routes } from '@angular/router'

export const routes: Routes = [
  { path: '', loadComponent: () => import('./account.component').then((m) => m.AccountComponent) },
  { path: 'review', loadComponent: () => import('./account-review/account-review.component').then((m) => m.AccountReviewComponent) },
  { path: 'details/:id', loadComponent: () => import('./account-details/account-details.component').then((m) => m.AccountDetailsComponent) },
  { path: ':accountId/event', loadComponent: () => import('../event/event-editor/event-editor.component').then((m) => m.EventEditorComponent) }
]
