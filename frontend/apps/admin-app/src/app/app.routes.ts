import { Route } from '@angular/router'
import { canActivateAuthRole, ForbiddenComponent, PageNotFoundComponent } from '@open-event/shared'
import { Roles } from '../shared/roles'
import { StartComponent } from '../shared/start/start.component'

export const appRoutes: Route[] = [
  { path: '', pathMatch: 'full', component: StartComponent },
  {
    path: 'event',
    loadChildren: () => import('../core/event/event.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.EVENT_ADMIN] }
  },
  {
    path: 'account',
    loadChildren: () => import('../core/account/account.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.ACCOUNT_ADMIN] }
  },
  {
    path: 'activity',
    loadChildren: () => import('../core/activity/activity.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.ACTIVITY_ADMIN] }
  },
  {
    path: 'address',
    loadChildren: () => import('../core/address/address.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.ADDRESS_ADMIN] }
  },
  {
    path: 'audience',
    loadChildren: () => import('../core/audience/audience.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.AUDIENCE_ADMIN] }
  },
  {
    path: 'category',
    loadChildren: () => import('../core/category/category.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.CATEGORY_ADMIN] }
  },
  {
    path: 'area',
    loadChildren: () => import('../core/area/area.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.GROUP_ADMIN] }
  },
  {
    path: 'property',
    loadChildren: () => import('../core/property/property.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.GROUP_ADMIN] }
  },
  {
    path: 'responsibility',
    loadChildren: () => import('../core/responsibility/responsibility.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.GROUP_ADMIN] }
  },
  {
    path: 'site',
    loadChildren: () => import('../core/site/site.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.SITE_ADMIN] }
  },
  {
    path: 'settings',
    loadChildren: () => import('../core/settings/settings.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.SETTINGS_ADMIN] }
  },
  {
    path: 'module',
    loadChildren: () => import('../core/module/module.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.SETTINGS_ADMIN] }
  },
  {
    path: 'cache',
    loadChildren: () => import('../core/cache/cache.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.CACHE_ADMIN] }
  },
  {
    path: 'mail',
    loadChildren: () => import('../core/mail/mail.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.MAIL_ADMIN] }
  },
  {
    path: 'newsletter',
    loadChildren: () => import('../core/newsletter/newsletter.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.MAIL_ADMIN] }
  },
  {
    path: 'notification',
    loadChildren: () => import('../core/notification/notification.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.MAIL_ADMIN] }
  },
  {
    path: 'history',
    loadChildren: () => import('../core/history/history.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.HISTORY_ADMIN] }
  },
  {
    path: 'search',
    loadChildren: () => import('../core/search/search.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.SEARCH_ADMIN] }
  },
  {
    path: 'issue',
    loadChildren: () => import('../core/issue/issue.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.ISSUE_ADMIN] }
  },
  {
    path: 'feedback',
    loadChildren: () => import('../core/feedback/feedback.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.FEEDBACK_ADMIN] }
  },
  {
    path: 'metrics',
    loadChildren: () => import('../core/metrics/metrics.routes').then((m) => m.routes),
    canActivate: [canActivateAuthRole],
    data: { roles: [Roles.METRICS_ADMIN] }
  },
  { path: 'forbidden', component: ForbiddenComponent },
  { path: '**', component: PageNotFoundComponent }
]
