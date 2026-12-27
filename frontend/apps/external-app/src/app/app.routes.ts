import { Route } from '@angular/router'

export const appRoutes: Route[] = [
  {
    path: 'event',
    loadChildren: () => import('../core/event/event.routes').then((m) => m.routes)
  },
  {
    path: 'room/:token',
    loadComponent: () => import('../core/room/room-approval/room-approval.component').then((m) => m.RoomApprovalComponent)
  }
]
