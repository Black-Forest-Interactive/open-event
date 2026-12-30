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
    path: 'appointment/:token',
    loadComponent: () => import('../core/appointment/appointment-answer/appointment-answer.component').then((m) => m.AppointmentAnswerComponent)
  },
  {
    path: 'kids/:token',
    loadComponent: () => import('../core/kids/kids-poll/kids-poll.component').then((m) => m.KidsPollComponent)
  },
  {
    path: 'privacy',
    loadComponent: () => import('../core/privacy/privacy.component').then((m) => m.PrivacyComponent)
  },
  {
    path: 'participant/:token',
    loadComponent: () => import('../core/participant/participant-review/participant-review.component').then((m) => m.ParticipantReviewComponent)
  },
  {
    path: 'room/:token',
    loadComponent: () => import('../core/room/room-approval/room-approval.component').then((m) => m.RoomApprovalComponent)
  }
]
