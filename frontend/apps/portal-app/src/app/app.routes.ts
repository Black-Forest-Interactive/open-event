import { Route } from '@angular/router'
import { canActivateAuthRole, ForbiddenComponent, PageNotFoundComponent } from '@open-event/shared'
import { canActivateModule } from '../shared/dashboard/module.guard'
import { Roles } from '../shared/roles'
import { StartComponent } from '../shared/start/start.component'

export const appRoutes: Route[] = [
  { path: '', pathMatch: 'full', component: StartComponent },
  {
    path: 'event',
    loadChildren: () => import('../core/event/event.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { module: 'event' }
  },
  {
    path: 'finder',
    loadChildren: () => import('../core/finder/finder.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { roles: [Roles.EVENT_READ], module: 'event' }
  },
  {
    path: 'group',
    loadChildren: () => import('../core/group/group.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { roles: [Roles.GROUP_READ], module: 'group' }
  },
  {
    path: 'team',
    loadChildren: () => import('../core/team/team.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { module: 'group' }
  },
  {
    path: 'lineup',
    loadChildren: () => import('../core/lineup/lineup.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { module: 'group' }
  },
  {
    path: 'kids',
    loadChildren: () => import('../core/kids/kids.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { module: ['worship', 'group'] }
  },
  {
    path: 'room',
    loadChildren: () => import('../core/room/room.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { module: ['group', 'site'] }
  },
  {
    path: 'service',
    loadChildren: () => import('../core/worship/worship.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { module: ['worship', 'site'] }
  },
  {
    path: 'song',
    loadChildren: () => import('../core/song/song.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { module: ['worship', 'site'] }
  },
  {
    path: 'notice',
    loadChildren: () => import('../core/notice/notice.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole, canActivateModule],
    data: { module: ['notice', 'site'] }
  },
  {
    path: 'account',
    loadChildren: () => import('../core/account/account.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.ACCOUNT_READ] }
  },
  {
    path: 'address',
    loadChildren: () => import('../core/address/address.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.ADDRESS_READ] }
  },
  {
    path: 'activity',
    loadChildren: () => import('../core/activity/activity.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.ACTIVITY_READ] }
  },
  {
    path: 'visit/:token',
    loadComponent: () => import('../core/visit/visit.component').then((m) => m.VisitComponent)
  },
  {
    path: 'share',
    loadChildren: () => import('../core/share/share.routes').then((m) => m.routes),
    data: { public: true }
  },
  {
    path: 'imprint',
    loadChildren: () => import('../core/imprint/imprint.routes').then((m) => m.routes),
    data: { public: true }
  },
  {
    path: 'feedback',
    loadChildren: () => import('../core/feedback/feedback.routes').then((m) => m.routes),
    data: { roles: [Roles.FEEDBACK_WRITE] }
  },
  { path: 'forbidden', component: ForbiddenComponent, data: { feedbackLink: '/feedback' } },
  { path: '**', component: PageNotFoundComponent }
]
