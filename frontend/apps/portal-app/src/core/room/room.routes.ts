import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./room-board/room-board.component').then((m) => m.RoomBoardComponent)
  },
  {
    path: 'own',
    loadComponent: () => import('./room-own/room-own.component').then((m) => m.RoomOwnComponent)
  },
  {
    path: 'requests',
    loadComponent: () => import('./room-requests/room-requests.component').then((m) => m.RoomRequestsComponent)
  },
  {
    path: 'details/:id',
    loadComponent: () => import('./room-details/room-details.component').then((m) => m.RoomDetailsComponent)
  }
]
