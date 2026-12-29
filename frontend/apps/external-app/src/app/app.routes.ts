import { Route } from '@angular/router'

export const appRoutes: Route[] = [
  {
    path: 'event',
    loadChildren: () => import('../core/event/event.routes').then((m) => m.routes)
  },
  {
    path: 'ticket/:token',
    loadComponent: () => import('../core/ticket/ticket-cancel/ticket-cancel.component').then((m) => m.TicketCancelComponent)
  },
  {
    path: 'privacy',
    loadComponent: () => import('../core/privacy/privacy.component').then((m) => m.PrivacyComponent)
  },
  {
    path: 'room/:token',
    loadComponent: () => import('../core/room/room-approval/room-approval.component').then((m) => m.RoomApprovalComponent)
  }
]
