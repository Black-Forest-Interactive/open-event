import type { RouteDef } from '../fixtures/test-fixture'

/**
 * Routes per app, derived from frontend/apps/<app>/src/app/app.routes.ts (+ child routes).
 * Routes with `params` need an id from the env (see test/.env.example) and are skipped otherwise.
 */
export const portalRoutes: RouteDef[] = [
  { name: 'event-board', path: '/event' },
  { name: 'event-saved', path: '/event/saved' },
  { name: 'event-registrations', path: '/event/regs' },
  { name: 'event-own', path: '/event/own' },
  { name: 'event-create', path: '/event/create' },
  { name: 'event-details', path: '/event/details/:id', params: { id: 'EVENT_ID' } },
  { name: 'event-edit', path: '/event/edit/:id', params: { id: 'EVENT_ID' } },
  { name: 'finder', path: '/finder' },
  { name: 'account', path: '/account' },
  { name: 'address', path: '/address' },
  { name: 'activity', path: '/activity' },
  { name: 'imprint', path: '/imprint' },
  { name: 'feedback', path: '/feedback' },
  { name: 'not-found', path: '/this-page-does-not-exist', dark: false }
]

export const adminRoutes: RouteDef[] = [
  'event',
  'account',
  'activity',
  'address',
  'audience',
  'category',
  'settings',
  'cache',
  'mail',
  'newsletter',
  'notification',
  'history',
  'search',
  'issue',
  'feedback',
  'metrics'
].map((p) => ({ name: p, path: `/${p}` }))

export const externalRoutes: RouteDef[] = [
  { name: 'event', path: '/event/:id', params: { id: 'EXTERNAL_EVENT_ID' } },
  { name: 'event-search', path: '/event/:id/search', params: { id: 'EXTERNAL_EVENT_ID' } }
]
