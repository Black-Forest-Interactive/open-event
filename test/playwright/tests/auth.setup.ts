import { expect, test as setup, type Browser, type Page } from '@playwright/test'
import fs from 'node:fs'
import path from 'node:path'
import { AUTH_DIR } from '../playwright.config'
import { IDS_FILE, VISITOR_STATE } from '../fixtures/seed-files'
import { initPage } from '../fixtures/test-fixture'
import { assignRole, createGroup, expectMails, expectMemberView, expectOnBoard, findOwnGroup, GROUP, leadGroup, OPEN_GROUP, requestToJoin } from './group-flows'
import { bookmark, createEvent, createFinder, ensureAddress, GAMES_NIGHT, participate, shareEvent, SUMMER_PARTY } from './portal-flows'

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
  await preparePortalData(page, browser, baseURL).catch((e) => {
    if (process.env['STRICT_SEED'] === '1') throw e
    const message = `could not prepare the portal test data, event detail screenshots are skipped: ${e}`
    console.warn(message)
    testInfo.annotations.push({ type: 'warning', description: message })
  })
})

async function saveState(page: Page, file: string) {
  const state = await page.context().storageState()
  if (new URL(page.url()).protocol === 'http:') {
    state.cookies = state.cookies.map((c) => ({ ...c, secure: false, sameSite: 'Lax' }))
  }
  fs.writeFileSync(file, JSON.stringify(state, null, 2))
}

async function login(page: Page, baseURL: string, user: string, password: string) {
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

async function preparePortalData(page: Page, browser: Browser, baseURL: string) {
  const visitorUser = process.env['VISITOR_TEST_USER']
  const visitorPassword = process.env['VISITOR_TEST_PASSWORD']
  const hasVisitor = !!visitorUser && !!visitorPassword
  fs.rmSync(IDS_FILE, { force: true })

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
    writeIds(ids)
  }
}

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

async function prepareLists(page: Page, eventId: string, ids: Record<string, string>) {
  await bookmark(page, eventId)
  await ensureAddress(page)
  ids['FINDER_ID'] = await createFinder(page)
}

function writeIds(ids: Record<string, string>) {
  console.log(`event ids for the detail screenshots: ${JSON.stringify(ids)}`)
  fs.writeFileSync(IDS_FILE, JSON.stringify(ids, null, 2))
}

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
