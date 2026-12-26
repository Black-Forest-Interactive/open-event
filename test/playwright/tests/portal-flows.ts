import { expect, type Page } from '@playwright/test'
import { test } from '../fixtures/test-fixture'

/**
 * Page states for the portal screenshots that are not reachable by URL alone.
 * Each function is a RouteDef.prepare: it runs after every load (light + dark reload), so it must
 * work from a freshly loaded page.
 */

export interface EventData {
  title: string
  shortText: string
  longText: string
  startTime: string
  endTime: string
  tags: string[]
  /** Keep the wizard's "save address" checkbox ticked (adds the address to the user's saved ones) */
  saveAddress: boolean
}

export const SUMMER_PARTY: EventData = {
  title: 'Sommerfest im Hof',
  shortText: 'Bitte Getränke und gute Laune mitbringen.',
  longText: 'Wir feiern gemeinsam den Sommer: Grillen, Musik und Spiele für Kinder. Für Sitzgelegenheiten ist gesorgt.',
  startTime: '16:00',
  endTime: '20:00',
  tags: ['Grillen', 'Familie'],
  saveAddress: true
}

export const GAMES_NIGHT: EventData = {
  title: 'Spieleabend im Gemeindehaus',
  shortText: 'Brettspiele für alle – eigene Lieblingsspiele gern mitbringen.',
  longText: 'Ein gemütlicher Abend mit Brett- und Kartenspielen. Für Snacks und Tee ist gesorgt, Anfänger sind herzlich willkommen.',
  startTime: '19:00',
  endTime: '22:00',
  tags: ['Spiele'],
  saveAddress: true
}

/** Event create wizard (/event/create), filled up to `step` (1 = Veranstaltung … 4 = Zusammenfassung). */
export function createWizardAt(step: 1 | 2 | 3 | 4, data: EventData = SUMMER_PARTY) {
  return async (page: Page) => {
    await fillGeneral(page, data)
    if (step === 1) return blur(page)

    await nextStep(page, 1)
    await fillLocation(page, data)
    if (step === 2) return blur(page)

    await nextStep(page, 2)
    await fillRegistration(page, data)
    if (step === 3) return blur(page)

    await nextStep(page, 3)
    await expect(page.locator('[data-tour="create-summary"]')).toBeVisible()
  }
}

/** Event details as a visitor, with the participate bottom sheet open. */
export async function openParticipateSheet(page: Page) {
  const button = participateButton(page)
  if ((await button.count()) === 0) test.skip(true, 'no participate button on this event (own, registered or closed)')
  await button.click()
  await expect(page.locator('mat-bottom-sheet-container')).toBeVisible()
}

/**
 * Creates and saves an event through the wizard as the logged-in user and returns its id.
 * Used by the login setup for the test events; the address is not added to the user's saved addresses.
 */
export async function createEvent(page: Page, data: EventData): Promise<string> {
  await page.goto('/event/create')
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
  await createWizardAt(4, { ...data, saveAddress: false })(page)
  const created = page.waitForResponse(
    (res) => res.request().method() === 'POST' && /\/portal\/event\/?(\?.*)?$/.test(res.url())
  )
  await page.locator('[data-tour="create-save"]').click()
  const response = await created
  expect(response.ok(), `create event "${data.title}": HTTP ${response.status()}`).toBeTruthy()
  const id = (await response.json())?.id
  expect(id, `create event "${data.title}": no id in response`).toBeTruthy()
  await page.waitForURL(/\/event\/own/)
  return String(id)
}

/** Registers the logged-in user for the event (1 person) via the participate sheet (no-op if already registered). */
export async function participate(page: Page, eventId: string) {
  await page.goto(`/event/details/${eventId}`)
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
  const cancel = page.getByRole('button', { name: /absagen|cancel participation/i }).filter({ visible: true })
  const button = participateButton(page)
  await expect(cancel.or(button).first(), `participate/cancel button on event ${eventId}`).toBeVisible()
  if (await cancel.count()) return
  await button.click()
  await page
    .locator('mat-bottom-sheet-container')
    .getByRole('button', { name: /anmeldung bestätigen|confirm/i })
    .click()
  await expect(page.locator('mat-bottom-sheet-container').getByText(/anmeldung bestätigt|confirmed/i)).toBeVisible()
}

/** Makes sure an own event has its public link (new events usually do) and returns the key used by the external app. */
export async function shareEvent(page: Page, eventId: string): Promise<string> {
  const loaded = page.waitForResponse((res) => res.request().method() === 'GET' && res.url().includes(`/portal/event/${eventId}/info`))
  await page.goto(`/event/details/${eventId}`)
  let share = (await (await loaded).json()).share?.share
  if (!share?.enabled) {
    const saved = page.waitForResponse((res) => res.request().method() === 'PUT' && /\/shared$/.test(res.url()))
    await page.locator('portal-share-settings mat-slide-toggle button').click()
    share = (await (await saved).json()).share?.share
  }
  expect(share?.enabled, `public link of event ${eventId}`).toBeTruthy()
  return String(share.id)
}

/** Puts the event on the logged-in user's saved list (no-op if already there). */
export async function bookmark(page: Page, eventId: string) {
  await page.goto(`/event/details/${eventId}`)
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
  const button = page.locator('[data-tour="details-bookmark"]')
  await expect(button).toBeVisible()
  // the icon ligature is the state: bookmark = saved, bookmark_border = not saved
  if ((await button.innerText()).trim() === 'bookmark') return
  const saved = page.waitForResponse((res) => res.request().method() === 'PUT' && /\/bookmark$/.test(res.url()))
  await button.click()
  const response = await saved
  expect(response.ok(), `bookmark event ${eventId}: HTTP ${response.status()}`).toBeTruthy()
}

/**
 * Saves an address for the logged-in user (no-op if there already is one).
 * App versions before the fix in address-change.component.ts send empty strings for lat/lon, which the backend
 * rejects (HTTP 400). Coordinates are filled in on the way; remove the route once the fix is deployed.
 */
export async function ensureAddress(page: Page) {
  await page.goto('/address')
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
  if (await page.locator('[data-tour="address-card"]').count()) return
  await page.route(/\/portal\/address$/, (route) => {
    if (route.request().method() !== 'POST') return route.continue()
    const body = route.request().postDataJSON()
    return route.continue({ postData: { ...body, lat: body.lat || 48.7758, lon: body.lon || 9.1829 } })
  })
  await page.locator('[data-tour="address-add"]').click()
  const dialog = page.locator('mat-dialog-container')
  const values = { street: 'Hauptstraße', streetNumber: '12', zip: '70173', city: 'Stuttgart', country: 'Deutschland' }
  for (const [name, value] of Object.entries(values)) await dialog.locator(`input[formcontrolname="${name}"]`).fill(value)
  await dialog.locator('.dialog-actions button').last().click()
  await expect(page.locator('[data-tour="address-card"]')).toBeVisible()
}

/**
 * Creates a finder whose period covers the test events, rates the first two suggestions (yes, later) and
 * returns its id. A new one on every run, as older ones do not contain the new events' date any more.
 */
export async function createFinder(page: Page): Promise<string> {
  await page.goto('/finder')
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
  await page.locator('portal-finder-board button').filter({ has: page.locator('mat-icon:text-is("add")') }).first().click()
  const editor = page.locator('portal-finder-editor-sheet')
  await editor.locator('input[formcontrolname="name"]').fill('Feste und Spiele')

  // The default period (30 days) can end before the 15th of next month: extend it by another month
  await editor.locator('mat-datepicker-toggle button').nth(1).click()
  const calendar = page.locator('mat-calendar')
  await calendar.locator('.mat-calendar-next-button').click()
  await calendar.locator('.mat-calendar-body-cell').filter({ hasText: /^\s*28\s*$/ }).click()
  await expect(calendar).toBeHidden()

  await editor.locator('button[type="submit"]').click()
  await page.waitForURL(/\/finder\/\d+/)
  const id = /\/finder\/(\d+)/.exec(page.url())![1]

  const open = page.locator('.ftab--discover .ftab__count')
  await expect(page.locator('portal-finder-session .ftabs')).toBeVisible()
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
  for (const answer of ['yes', 'maybe']) {
    const left = Number(await open.innerText())
    if (left < 2) break // keep a suggestion for the session screenshot
    const saved = page.waitForResponse((res) => res.request().method() !== 'GET' && /\/portal\/finder\//.test(res.url()))
    await page.locator(`.swbtn--${answer}`).click()
    expect((await saved).ok(), `rate finder suggestion "${answer}"`).toBeTruthy()
    await expect(open).toHaveText(String(left - 1))
  }
  return id
}

function participateButton(page: Page) {
  return page
    .getByRole('button', { name: /teilnehmen|auf warteliste anmelden|participate|join waiting list/i })
    .filter({ visible: true })
    .first()
}

async function fillGeneral(page: Page, data: EventData) {
  await page.locator('input[formcontrolname="title"]').fill(data.title)
  await page.locator('input[formcontrolname="shortText"]').fill(data.shortText)
  await page.locator('textarea[formcontrolname="longText"]').fill(data.longText)

  // Pick the 15th of next month via the datepicker, independent of the locale's date format
  await page.locator('mat-datepicker-toggle button').filter({ visible: true }).first().click()
  const calendar = page.locator('mat-calendar')
  await expect(calendar).toBeVisible()
  await calendar.locator('.mat-calendar-next-button').click()
  await calendar
    .locator('.mat-calendar-body-cell:not(.mat-calendar-body-disabled)')
    .filter({ hasText: /^\s*15\s*$/ })
    .click()
  await expect(calendar).toBeHidden()

  await page.locator('input[formcontrolname="startTime"]').fill(data.startTime)
  await page.locator('input[formcontrolname="endTime"]').fill(data.endTime)
}

async function fillLocation(page: Page, data: EventData) {
  // With saved addresses the wizard preselects one; otherwise the "new address" form is shown
  const street = page.locator('input[formcontrolname="street"]')
  if (!(await street.isVisible()) || (await street.inputValue())) return
  await street.fill('Hauptstraße')
  await page.locator('input[formcontrolname="streetNumber"]').fill('12')
  await page.locator('input[formcontrolname="zip"]').fill('70173')
  await page.locator('input[formcontrolname="city"]').fill('Stuttgart')
  if (!data.saveAddress) await page.locator('mat-checkbox[formcontrolname="saveAddress"] input').uncheck()
}

async function fillRegistration(page: Page, data: EventData) {
  const tagInput = page.locator('input[placeholder="New tag..."]')
  if (!(await tagInput.isVisible())) return
  for (const tag of data.tags) {
    await tagInput.fill(tag)
    await tagInput.press('Enter')
  }
}

async function nextStep(page: Page, index: number) {
  const next = page.locator('.wizard-next')
  await expect(next).toBeEnabled()
  await next.click()
  await expect(page.locator('mat-step-header').nth(index)).toHaveAttribute('aria-selected', 'true')
}

/** Remove focus so no focused field / open overlay ends up in the screenshot. */
async function blur(page: Page) {
  await page.evaluate(() => (document.activeElement as HTMLElement | null)?.blur())
}
