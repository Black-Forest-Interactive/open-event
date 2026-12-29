import { Routes } from '@angular/router'

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./event-board/event-board.component').then((m) => m.EventBoardComponent)
  },
  {
    path: 'saved',
    loadComponent: () => import('./event-board-saved/event-board-saved.component').then((m) => m.EventBoardSavedComponent)
  },
  {
    path: 'regs',
    loadComponent: () => import('./event-board-regs/event-board-regs.component').then((m) => m.EventBoardRegsComponent)
  },
  {
    path: 'own',
    loadComponent: () => import('./event-board-own/event-board-own.component').then((m) => m.EventBoardOwnComponent)
  },
  {
    path: 'create',
    loadComponent: () => import('./event-create/event-create.component').then((m) => m.EventCreateComponent)
  },
  {
    path: 'details/:id',
    loadComponent: () => import('./event-details/event-details.component').then((m) => m.EventDetailsComponent)
  },
  {
    path: 'admission/:id',
    loadComponent: () => import('./event-admission/event-admission.component').then((m) => m.EventAdmissionComponent)
  },
  {
    path: 'booking/:id',
    loadComponent: () => import('./event-booking/event-booking.component').then((m) => m.EventBookingComponent)
  },
  {
    path: 'reservation/:id',
    loadComponent: () => import('./event-reservation/event-reservation.component').then((m) => m.EventReservationComponent)
  },
  {
    path: 'ticket-overview/:id',
    loadComponent: () => import('./event-ticket-overview/event-ticket-overview.component').then((m) => m.EventTicketOverviewComponent)
  },
  {
    path: 'tickets/:id',
    loadComponent: () => import('./event-tickets/event-tickets.component').then((m) => m.EventTicketsComponent)
  },
  {
    path: 'edit/:id',
    loadComponent: () => import('./event-edit/event-edit.component').then((m) => m.EventEditComponent)
  },
  {
    path: 'copy/:id',
    loadComponent: () => import('./event-copy/event-copy.component').then((m) => m.EventCopyComponent)
  },
  {
    path: 'admin/:id',
    loadComponent: () => import('./event-admin/event-admin.component').then((m) => m.EventAdminComponent)
  }
]
