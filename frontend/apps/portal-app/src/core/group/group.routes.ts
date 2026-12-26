import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./group-board/group-board.component').then((m) => m.GroupBoardComponent)
  },
  {
    path: 'create',
    loadComponent: () => import('./group-edit/group-edit.component').then((m) => m.GroupEditComponent)
  },
  {
    path: 'details/:id',
    loadComponent: () => import('./group-details/group-details.component').then((m) => m.GroupDetailsComponent)
  },
  {
    path: 'members/:id',
    loadComponent: () => import('./group-members/group-members.component').then((m) => m.GroupMembersComponent)
  },
  {
    path: 'edit/:id',
    loadComponent: () => import('./group-edit/group-edit.component').then((m) => m.GroupEditComponent)
  }
]
