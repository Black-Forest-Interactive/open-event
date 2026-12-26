import { expect, test as setup, type Browser, type Page } from '@playwright/test'
import fs from 'node:fs'
import path from 'node:path'
import { AUTH_DIR } from '../playwright.config'
import { IDS_FILE, VISITOR_STATE } from '../fixtures/seed-files'
import { initPage } from '../fixtures/test-fixture'
import { assignRole, createGroup, expectMails, expectMemberView, expectOnBoard, findOwnGroup, GROUP, leadGroup, OPEN_GROUP, requestToJoin } from './group-flows'
import { bookmark, createEvent, createFinder, ensureAddress, GAMES_NIGHT, participate, shareEvent, SUMMER_PARTY } from './portal-flows'

/**
 * Logs the test user in through the Keycloak login page once per app and stores the
 * session (Keycloak SSO cookies + app storage) for all viewport projects of that app.
 *
 * For the portal it also prepares the event-detail screenshots in three roles (see `preparePortalData`).
 */
setup('login', async ({ page, browser }, testInfo) => {
  setup.setTimeout(300_000)
  const app = testInfo.project.metadata['app'] as string
  const baseURL = testInfo.project.use.baseURL!
  const prefix = app.toUpperCase()
  const user = process.env[`${prefix}_TEST_USER`] ?? process.env['TEST_USER']
  const password = process.env[`${prefix}_TEST_PASSWORD`] ?? process.env['TEST_PASSWORD']
  if (!user || !password) throw new Error(`TEST_USER/TEST_PASSWORD (or ${prefix}_TEST_*) not set`)

  fs.mkdirSync(AUTH_DIR, { recursive: true })
  await login(page, baseURL, user, password)
  await saveState(page, path.join(AUTH_DIR, `${app}.json`))

  if (app !== 'portal') return
  // Test data is a bonus: if it fails, the screenshots still run, only the detail routes without an id are skipped
  // (STRICT_SEED=1, used by the local stack: there it has to work, so a failure stops the run)
  await preparePortalData(page, browser, baseURL).catch((e) => {
    if (process.env['STRICT_SEED'] === '1') throw e
    const message = `could not prepare the portal test data, event detail screenshots are skipped: ${e}`
    console.warn(message)
    testInfo.annotations.push({ type: 'warning', description: message })
  })
})

/**
 * Keycloak marks its cookies as secure. Chromium sends those to http://localhost as well, WebKit (iPhone, iPad)
 * does not and would end up on the login page, so the flag is dropped for a target without https.
 */
async function saveState(page: Page, file: string) {
  const state = await page.context().storageState()
  if (new URL(page.url()).protocol === 'http:') {
    state.cookies = state.cookies.map((c) => ({ ...c, secure: false, sameSite: 'Lax' }))
  }
  fs.writeFileSync(file, JSON.stringify(state, null, 2))
}

async function login(page: Page, baseURL: string, user: string, password: string) {
  // onboarding tours would cover the wizard / detail pages used for seeding
  await page.context().addInitScript(initPage, { hideTours: true })
  await page.goto('/')
  await page.locator('#username').fill(user)
  await page.locator('#password').fill(password)
  await page.locator('#kc-login').click()
  await completeKeycloakProfile(page, baseURL)

  await page.waitForURL((url) => url.href.startsWith(baseURL), { timeout: 30_000 })
  await page.waitForLoadState('networkidle')
  await expect(page.locator('#kc-login')).toHaveCount(0)
}

/**
 * Keycloak asks for missing profile data ("Informationen aktualisieren") on the first login of a user
 * without first/last name. Fill in placeholders so the login can finish.
 */
async function completeKeycloakProfile(page: Page, baseURL: string) {
  const firstName = page.locator('#firstName')
  const done = page.waitForURL((url) => url.href.startsWith(baseURL), { timeout: 30_000 }).then(() => false, () => false)
  const profileForm = firstName.waitFor({ timeout: 30_000 }).then(() => true, () => false)
  if (!(await Promise.race([done, profileForm]))) return
  if (!(await firstName.inputValue())) await firstName.fill('Test')
  const lastName = page.locator('#lastName')
  if (!(await lastName.inputValue())) await lastName.fill('Besucher')
  await page.locator('input[type="submit"], button[type="submit"]').first().click()
}

/**
 * Event ids for the role-specific detail screenshots (an id set in the env always wins):
 *  - OWN_EVENT_ID         organizer view (TEST_USER)
 *  - PARTICIPANT_EVENT_ID view of a visitor who is registered
 *  - VISITOR_EVENT_ID     view of a visitor who is not registered
 *
 * Unless SEED_EVENTS=0, TEST_USER creates new events through the wizard on every run ("Sommerfest im Hof",
 * with a visitor user also "Spieleabend im Gemeindehaus"). They are never deleted, on purpose: the data on
 * the target grows with every run. With VISITOR_TEST_USER set, that user registers for the first one and
 * bookmarks it, so all three roles come from the new events and the visitor's saved/registrations lists are
 * filled, saves an address (once) and creates a finder. Without a visitor user the test user does this, the visitor session is the test user's own
 * and the visitor ids are looked up read-only on the boards (a role without a matching event is skipped).
 */
async function preparePortalData(page: Page, browser: Browser, baseURL: string) {
  const visitorUser = process.env['VISITOR_TEST_USER']
  const visitorPassword = process.env['VISITOR_TEST_PASSWORD']
  const hasVisitor = !!visitorUser && !!visitorPassword
  fs.rmSync(IDS_FILE, { force: true })

  // default for the visitor routes; replaced by the visitor's session once that login worked
  await saveState(page, VISITOR_STATE)
  const ids: Record<string, string> = hasVisitor ? {} : await discoverEventIds(page)
  try {
    if (process.env['SEED_EVENTS'] === '0') return

    const registered = await createEvent(page, SUMMER_PARTY)
    ids['OWN_EVENT_ID'] = registered
    ids['EXTERNAL_EVENT_ID'] = await shareEvent(page, registered)
    if (!hasVisitor) return await prepareLists(page, registered, ids)
    const open = await createEvent(page, GAMES_NIGHT)

    const context = await browser.newContext({ baseURL, locale: 'de-DE', timezoneId: 'Europe/Berlin' })
    try {
      const visitor = await context.newPage()
      await login(visitor, baseURL, visitorUser!, visitorPassword!)
      await saveState(visitor, VISITOR_STATE)
      ids['VISITOR_EVENT_ID'] = open
      await participate(visitor, registered)
      ids['PARTICIPANT_EVENT_ID'] = registered
      await prepareLists(visitor, registered, ids)
      await prepareGroups(page, visitor, ids)
    } finally {
      await context.close()
    }
  } finally {
    // whatever is known so far, so a partial failure still yields the roles that worked
    writeIds(ids)
  }
}

/**
 * Two home groups of the test user: the visitor becomes a member of the first one, the second one stays open.
 * They are created once with the whole flow; later runs on the same data use them again.
 */
async function prepareGroups(leader: Page, visitor: Page, ids: Record<string, string>) {
  ids['OPEN_GROUP_ID'] = (await findOwnGroup(leader, OPEN_GROUP.title)) ?? (await createGroup(leader, OPEN_GROUP))
  const existing = await findOwnGroup(leader, GROUP.title)
  if (existing) {
    ids['GROUP_ID'] = existing
    return
  }
  const id = await createGroup(leader, GROUP)
  await expectOnBoard(visitor, GROUP.title)
  await requestToJoin(visitor, id)
  await leadGroup(leader, id)
  await assignRole(leader, id)
  await expectMemberView(visitor, id)
  ids['GROUP_ID'] = id
  await expectMails(leader, [`Neue Anfrage für ${GROUP.title}`, `Willkommen bei ${GROUP.title}`, `Neuigkeit aus ${GROUP.title}`])
}

/** Fills the pages that would be empty otherwise: saved list, addresses and finder. */
async function prepareLists(page: Page, eventId: string, ids: Record<string, string>) {
  await bookmark(page, eventId)
  await ensureAddress(page)
  ids['FINDER_ID'] = await createFinder(page)
}

function writeIds(ids: Record<string, string>) {
  console.log(`event ids for the detail screenshots: ${JSON.stringify(ids)}`)
  fs.writeFileSync(IDS_FILE, JSON.stringify(ids, null, 2))
}

/** Read-only fallback: first own event, first registration, first other event on the discover board. */
async function discoverEventIds(page: Page): Promise<Record<string, string>> {
  const own = await eventIdsOn(page, '/event/own')
  const regs = await eventIdsOn(page, '/event/regs')
  const board = await eventIdsOn(page, '/event')

  const ids: Record<string, string> = {}
  const set = (key: string, value: string | undefined) => {
    if (value) ids[key] = value
  }
  set('OWN_EVENT_ID', own[0])
  set('PARTICIPANT_EVENT_ID', regs.find((id) => !own.includes(id)))
  set('VISITOR_EVENT_ID', board.find((id) => !own.includes(id) && !regs.includes(id)))
  return ids
}

async function eventIdsOn(page: Page, url: string): Promise<string[]> {
  await page.goto(url)
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
  const links = page.locator('a[href*="/event/details/"]')
  await links.first().waitFor({ timeout: 10_000 }).catch(() => undefined)
  const hrefs = await links.evaluateAll((as) => as.map((a) => a.getAttribute('href') ?? ''))
  const ids = hrefs.map((h) => /\/event\/details\/([^/?#]+)/.exec(h)?.[1]).filter((id): id is string => !!id)
  return [...new Set(ids)]
}
