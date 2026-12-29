import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./team-board/team-board.component').then((m) => m.TeamBoardComponent)
  },
  {
    path: 'create',
    loadComponent: () => import('../group/group-edit/group-edit.component').then((m) => m.GroupEditComponent),
    data: { scope: 'team' }
  },
  {
    path: 'invitation/:token',
    loadComponent: () => import('./team-invitation/team-invitation.component').then((m) => m.TeamInvitationComponent)
  },
  {
    path: 'details/:id',
    loadComponent: () => import('../group/group-details/group-details.component').then((m) => m.GroupDetailsComponent),
    data: { scope: 'team' }
  },
  {
    path: 'members/:id',
    loadComponent: () => import('../group/group-members/group-members.component').then((m) => m.GroupMembersComponent),
    data: { scope: 'team' }
  },
  {
    path: 'appointment/:id',
    loadComponent: () => import('../group/group-appointment-edit/group-appointment-edit.component').then((m) => m.GroupAppointmentEditComponent),
    data: { scope: 'team' }
  },
  {
    path: 'appointment/:id/:appointmentId',
    loadComponent: () => import('../group/group-appointment-edit/group-appointment-edit.component').then((m) => m.GroupAppointmentEditComponent),
    data: { scope: 'team' }
  },
  {
    path: 'mail/:id',
    loadComponent: () => import('../group/group-mail/group-mail.component').then((m) => m.GroupMailComponent),
    data: { scope: 'team' }
  },
  {
    path: 'edit/:id',
    loadComponent: () => import('../group/group-edit/group-edit.component').then((m) => m.GroupEditComponent),
    data: { scope: 'team' }
  }
]
