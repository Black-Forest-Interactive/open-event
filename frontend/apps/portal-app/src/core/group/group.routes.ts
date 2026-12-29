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
    path: 'appointment/:id',
    loadComponent: () => import('./group-appointment-edit/group-appointment-edit.component').then((m) => m.GroupAppointmentEditComponent)
  },
  {
    path: 'appointment/:id/:appointmentId',
    loadComponent: () => import('./group-appointment-edit/group-appointment-edit.component').then((m) => m.GroupAppointmentEditComponent)
  },
  {
    path: 'mail/:id',
    loadComponent: () => import('./group-mail/group-mail.component').then((m) => m.GroupMailComponent)
  },
  {
    path: 'edit/:id',
    loadComponent: () => import('./group-edit/group-edit.component').then((m) => m.GroupEditComponent)
  }
]
