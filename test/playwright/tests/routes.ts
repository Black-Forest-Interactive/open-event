import type { RouteDef } from '../fixtures/test-fixture'
import { openMemberEdit } from './group-flows'
import { createWizardAt, openParticipateSheet } from './portal-flows'
import {
  boardLayout,
  editProfile,
  mockActivities,
  openByIcon,
  openBySelector,
  openEventDelete,
  openFilterSheet,
  openNavDrawer,
  openOwnAction,
  openOrganizerMenu,
  openParticipateManual,
  openSharePoster,
  showFinderYesList
} from './portal-overlays'

const OWN = { path: '/event/details/:id', params: { id: 'OWN_EVENT_ID' } }
const PARTICIPANT = { path: '/event/details/:id', params: { id: 'PARTICIPANT_EVENT_ID' }, as: 'visitor' } as const
const MANAGE = { path: '/event/admin/:id', params: { id: 'OWN_EVENT_ID' } }
/** Organizer actions on the event details */
const ORGANIZER_CARD = '[data-tour="details-registration"]'

/**
 * Routes per app, derived from frontend/apps/<app>/src/app/app.routes.ts (+ child routes).
 * Routes with `params` need an id from the env (see test/.env.example) or found by the login setup
 * (tests/auth.setup.ts), and are skipped otherwise.
 */
export const portalRoutes: RouteDef[] = [
  { name: 'event-board', path: '/event' },
  { name: 'event-board-cards', path: '/event', prepare: boardLayout('cards') },
  { name: 'event-board-calendar', path: '/event', prepare: boardLayout('calendar') },
  { name: 'event-board-map', path: '/event', prepare: boardLayout('map') },
  { name: 'event-board-filter-sheet', path: '/event', prepare: openFilterSheet },
  { name: 'nav-drawer', path: '/event', prepare: openNavDrawer },
  { name: 'user-menu', path: '/event', prepare: openBySelector('lib-app-toolbar button[aria-haspopup="menu"]', 'menu') },
  // The visitor has a bookmark and a registration from the login setup; the test user's lists are empty
  { name: 'event-saved', path: '/event/saved', as: 'visitor' },
  { name: 'event-registrations', path: '/event/regs', as: 'visitor' },
  { name: 'event-own', path: '/event/own' },
  { name: 'event-own-quick-edit', path: '/event/own', prepare: openOwnAction('edit') },
  { name: 'event-own-text-edit', path: '/event/own', prepare: openOwnAction('notes') },
  {
    name: 'event-own-category-menu',
    path: '/event/own',
    prepare: openBySelector('[data-tour="own-chips"] button:nth-child(1)', 'popover')
  },
  {
    name: 'event-own-audience-menu',
    path: '/event/own',
    prepare: openBySelector('[data-tour="own-chips"] button:nth-child(2)', 'popover')
  },
  { name: 'event-create', path: '/event/create' },
  { name: 'event-create-1-event', path: '/event/create', prepare: createWizardAt(1) },
  { name: 'event-create-2-location', path: '/event/create', prepare: createWizardAt(2) },
  { name: 'event-create-3-misc', path: '/event/create', prepare: createWizardAt(3) },
  { name: 'event-create-4-summary', path: '/event/create', prepare: createWizardAt(4) },
  // Event details in three roles: organizer, visitor (not registered), visitor registered for the event
  { name: 'event-details-organizer', path: '/event/details/:id', params: { id: 'OWN_EVENT_ID' } },
  { name: 'event-details-visitor', path: '/event/details/:id', params: { id: 'VISITOR_EVENT_ID' }, as: 'visitor' },
  {
    name: 'event-details-visitor-participate',
    path: '/event/details/:id',
    params: { id: 'VISITOR_EVENT_ID' },
    as: 'visitor',
    prepare: openParticipateSheet
  },
  {
    name: 'event-details-participant',
    path: '/event/details/:id',
    params: { id: 'PARTICIPANT_EVENT_ID' },
    as: 'visitor'
  },
  // Dialogs and sheets on the event details (opened only, never submitted)
  { name: 'event-organizer-menu', ...OWN, prepare: openOrganizerMenu },
  { name: 'event-broadcast', ...OWN, prepare: openByIcon('campaign', ORGANIZER_CARD) },
  { name: 'event-share-link', ...OWN, prepare: openByIcon('share', ORGANIZER_CARD) },
  { name: 'event-share-poster', ...OWN, prepare: openSharePoster },
  { name: 'event-cancel', ...OWN, prepare: openByIcon('event_busy', ORGANIZER_CARD) },
  { name: 'event-delete', ...OWN, prepare: openEventDelete },
  { name: 'registration-edit', ...PARTICIPANT, prepare: openByIcon('manage_accounts') },
  { name: 'registration-cancel', ...PARTICIPANT, prepare: openByIcon('person_remove') },
  { name: 'event-manage', ...MANAGE },
  { name: 'event-manage-participant-edit', ...MANAGE, prepare: openByIcon('manage_accounts') },
  { name: 'event-manage-participant-remove', ...MANAGE, prepare: openByIcon('person_remove') },
  { name: 'event-manage-participant-add', ...MANAGE, prepare: openParticipateManual },
  { name: 'event-copy', path: '/event/copy/:id', params: { id: 'OWN_EVENT_ID' } },
  { name: 'event-edit', path: '/event/edit/:id', params: { id: 'OWN_EVENT_ID' } },
  // Finder and address belong to the visitor (login setup)
  { name: 'finder', path: '/finder', as: 'visitor' },
  { name: 'finder-create', path: '/finder', as: 'visitor', prepare: openByIcon('add') },
  { name: 'finder-session', path: '/finder/:id', params: { id: 'FINDER_ID' }, as: 'visitor' },
  { name: 'finder-session-yes', path: '/finder/:id', params: { id: 'FINDER_ID' }, as: 'visitor', prepare: showFinderYesList },
  // Home groups (login setup): the test user leads both, the visitor is a member of GROUP_ID only
  { name: 'group-board', path: '/group' },
  { name: 'group-create', path: '/group/create' },
  { name: 'group-details-leader', path: '/group/details/:id', params: { id: 'GROUP_ID' } },
  { name: 'group-details-member', path: '/group/details/:id', params: { id: 'GROUP_ID' }, as: 'visitor' },
  { name: 'group-details-visitor', path: '/group/details/:id', params: { id: 'OPEN_GROUP_ID' }, as: 'visitor' },
  { name: 'group-members', path: '/group/members/:id', params: { id: 'GROUP_ID' } },
  { name: 'group-members-edit', path: '/group/members/:id', params: { id: 'GROUP_ID' }, prepare: openMemberEdit },
  { name: 'group-edit', path: '/group/edit/:id', params: { id: 'GROUP_ID' } },
  { name: 'account', path: '/account' },
  { name: 'account-edit', path: '/account', prepare: editProfile },
  { name: 'address', path: '/address', as: 'visitor' },
  { name: 'address-create', path: '/address', as: 'visitor', prepare: openByIcon('add') },
  { name: 'address-edit', path: '/address', as: 'visitor', prepare: openByIcon('edit') },
  { name: 'address-delete', path: '/address', as: 'visitor', prepare: openByIcon('delete') },
  { name: 'activity', path: '/activity' },
  // Made-up notifications (mocked API), see mockActivities
  { name: 'activity-mocked', path: '/activity', before: mockActivities },
  {
    name: 'activity-menu-mocked',
    path: '/event',
    before: mockActivities,
    prepare: openBySelector('portal-activity-indicator button', 'popover')
  },
  { name: 'imprint', path: '/imprint' },
  { name: 'feedback', path: '/feedback' },
  { name: 'forbidden', path: '/forbidden' },
  { name: 'not-found', path: '/this-page-does-not-exist', dark: false }
]

export const adminRoutes: RouteDef[] = [
  'event',
  'account',
  'activity',
  'address',
  'audience',
  'category',
  'area',
  'property',
  'responsibility',
  'settings',
  'module',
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

/** Relative paths, so an EXTERNAL_URL with a sub path (https://host/external/) works */
export const externalRoutes: RouteDef[] = [
  { name: 'event', path: 'event/:id', params: { id: 'EXTERNAL_EVENT_ID' } },
  { name: 'event-search', path: 'event/:id/search', params: { id: 'EXTERNAL_EVENT_ID' } }
]
