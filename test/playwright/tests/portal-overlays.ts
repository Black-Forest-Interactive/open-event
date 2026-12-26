import { expect, type Locator, type Page } from '@playwright/test'
import { test } from '../fixtures/test-fixture'

/**
 * Opens dialogs, sheets, menus and view modes of the portal for the screenshots (RouteDef.prepare).
 * Nothing in here submits anything: overlays are only opened. Buttons are found by their mat-icon or
 * `data-tour` attribute, so this does not depend on the language.
 */

const OVERLAY = 'mat-dialog-container, mat-bottom-sheet-container'
const MENU = '.mat-mdc-menu-panel'
const POPOVER = '.popover[role="dialog"]'

const iconButton = (page: Page, scope: string, icon: string) =>
  page
    .locator(scope)
    .locator('button')
    .filter({ has: page.locator(`mat-icon:text-is("${icon}")`) })
    .filter({ visible: true })
    .first()

async function openOverlay(page: Page, button: Locator, overlay = OVERLAY) {
  await button.click()
  await expect(page.locator(overlay).filter({ visible: true }).first()).toBeVisible()
}

/** Click the first visible button with this icon inside `scope` and wait for the dialog / sheet. */
export const openByIcon = (icon: string, scope = 'mat-sidenav-content') => (page: Page) =>
  openOverlay(page, iconButton(page, scope, icon))

/** Click the first visible element matching `selector` and wait for the dialog / sheet (or menu, popover). */
export const openBySelector = (selector: string, overlay: 'dialog' | 'menu' | 'popover' = 'dialog') => (page: Page) =>
  openOverlay(page, page.locator(selector).filter({ visible: true }).first(), { dialog: OVERLAY, menu: MENU, popover: POPOVER }[overlay])

/** Discover board in another layout; the toggle only exists on wider screens. */
export const boardLayout = (layout: 'cards' | 'calendar' | 'map') => async (page: Page) => {
  const toggle = page.locator(`mat-button-toggle[value="${layout}"]`)
  test.skip((await toggle.count()) === 0, 'no layout toggle on small screens')
  await toggle.click()
  await expect(toggle).toHaveClass(/mat-button-toggle-checked/)
  // map tiles are loaded after the map was rendered
  if (layout === 'map') {
    await expect(page.locator('.leaflet-container')).toBeVisible()
    await page.waitForTimeout(1500)
  }
}

/** Filter panel of the discover / own board; only small screens have it, others show the filter inline. */
export async function openFilterSheet(page: Page) {
  const button = page.locator('button[data-tour="event-filter"]')
  test.skip((await button.count()) === 0, 'filter is shown inline on wide screens')
  await button.click()
  await expect(button).toHaveAttribute('aria-expanded', 'true')
}

/** Navigation drawer behind the tab bar's menu button; only small screens have it. */
export async function openNavDrawer(page: Page) {
  const button = page.locator('lib-app-tabs button').filter({ has: page.locator('mat-icon:text-is("menu")') })
  test.skip((await button.count()) === 0, 'navigation is always visible on wide screens')
  await button.click()
  await expect(page.locator('mat-sidenav')).toBeVisible()
}

/** Entry of the "more" menu of the first own event; the direct action buttons only exist on wider screens. */
export const openOwnAction = (icon: string) => async (page: Page) => {
  await openBySelector('[data-tour="own-text"]', 'menu')(page)
  await openOverlay(page, page.locator(`${MENU} button`).filter({ has: page.locator(`mat-icon:text-is("${icon}")`) }))
}

/** "More" menu of the organizer on the event details. */
export const openOrganizerMenu = (page: Page) =>
  openOverlay(page, iconButton(page, '[data-tour="details-registration"]', 'more_vert'), MENU)

export async function openEventDelete(page: Page) {
  await openOrganizerMenu(page)
  await openOverlay(page, page.locator(`${MENU} button`).filter({ has: page.locator('mat-icon:text-is("delete")') }))
}

export async function openSharePoster(page: Page) {
  await openByIcon('share', '[data-tour="details-registration"]')(page)
  await page.locator(OVERLAY).locator('mat-button-toggle[value="poster"]').click()
  await expect(page.locator(OVERLAY).locator('iframe')).toBeVisible({ timeout: 20_000 })
  await page.waitForTimeout(1000)
}

/** Only offered to users with the registration manage/admin role. */
export async function openParticipateManual(page: Page) {
  await expect(page.locator('portal-registration-moderation')).toBeVisible()
  const button = iconButton(page, 'portal-registration-moderation', 'person_add')
  test.skip((await button.count()) === 0, 'test user has no registration manage role')
  await openOverlay(page, button)
}

export async function editProfile(page: Page) {
  await page.locator('[data-tour="profile-edit"]').click()
  await expect(page.locator('portal-account-profile input').first()).toBeVisible()
}

/** Finder session: list of the events rated with "yes" (the login setup rated one). */
export async function showFinderYesList(page: Page) {
  await page.locator('.ftab').nth(1).click()
  await expect(page.locator('portal-finder-rated-list')).toBeVisible()
}

/**
 * Answers the activity API with made-up notifications, to show every kind of entry (read/unread, long titles)
 * independent of what happened on the target. Everything else on the page is real.
 */
export async function mockActivities(page: Page) {
  const entry = (id: number, title: string, source: string, type: string, read: boolean) => ({
    read,
    activity: {
      id,
      title,
      source,
      referenceId: 1,
      type,
      timestamp: `2026-01-0${id}T1${id}:30:00`,
      actor: { id: 1, email: 'demo@example.com', firstName: 'Erika', lastName: 'Beispiel', iconUrl: '' }
    }
  })
  const items = [
    entry(5, 'Sommerfest im Hof - Erika Beispiel', 'registration', 'registration.participant.accepted', false),
    entry(4, 'Spieleabend im Gemeindehaus', 'event', 'event.changed', false),
    entry(3, 'Gemeinsames Frühstück mit einem besonders langen Titel, der auf dem Handy nicht in eine Zeile passt', 'event', 'event.canceled', false),
    entry(2, 'Sommerfest im Hof - Erika Beispiel', 'registration', 'registration.participant.changed', true),
    entry(1, 'Spieleabend im Gemeindehaus - Erika Beispiel', 'registration', 'registration.participant.declined', true)
  ]
  const unread = items.filter((i) => !i.read)
  await page.route(/\/portal\/activity\/unread\/amount/, (r) => r.fulfill({ json: unread.length }))
  await page.route(/\/portal\/activity\/unread\/info/, (r) => r.fulfill({ json: unread }))
  await page.route(/\/portal\/activity\/recent/, (r) =>
    r.fulfill({
      json: { content: items, pageable: { number: 0, size: 25, sort: { orderBy: [] } }, totalSize: items.length, totalPages: 1 }
    })
  )
}
