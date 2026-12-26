import AxeBuilder from '@axe-core/playwright'
import { expect, test as base, type Page, type TestInfo } from '@playwright/test'
import fs from 'node:fs'
import path from 'node:path'
import { RUN_DIR } from '../playwright.config'
import { IDS_FILE } from './seed-files'
import { collectLayoutFindings, type LayoutFinding } from './layout-checks'

export interface RouteDef {
  /** Stable, file-name safe name, e.g. "event-board" */
  name: string
  /** Path relative to the app base URL; `:id` placeholders are filled from `params` */
  path: string
  /**
   * Variable name per placeholder, e.g. { id: 'OWN_EVENT_ID' }. Taken from the env, otherwise from the ids
   * the login setup found in the app (see `discovered-ids.json`). The route is skipped if neither has it.
   */
  params?: Record<string, string>
  /** Also capture a dark-mode screenshot (default true) */
  dark?: boolean
  /**
   * Brings the page into the state to capture (fill a wizard step, open a sheet, …). Runs after every load,
   * i.e. again after the reload for the dark-mode screenshot.
   */
  prepare?: (page: Page) => Promise<void>
  /** Runs once before the page is opened, e.g. to mock an API that has no data for the test users */
  before?: (page: Page) => Promise<void>
  /** Session to use: the test user (default) or the visitor user (portal only, see tests/auth.setup.ts) */
  as?: 'visitor'
}

export interface PageRecord {
  app: string
  viewport: string
  route: string
  path: string
  url: string
  title: string
  viewportSize: { width: number; height: number } | null
  /**
   * `light`/`dark` show the first screen. The app scrolls inside an inner container (mat-sidenav-content),
   * so `fullPage` cannot capture the rest: `lightScroll`/`darkScroll` are that container scrolled down one
   * screen at a time (`<route>.scroll1.png`, …), the last one possibly overlapping the previous.
   */
  screenshots: { light: string; dark?: string; lightScroll?: string[]; darkScroll?: string[] }
  consoleErrors: string[]
  pageErrors: string[]
  failedRequests: { url: string; status: number | string; method: string }[]
  layoutFindings: LayoutFinding[]
  a11yViolations: { id: string; impact: string | null | undefined; help: string; nodes: number; targets: string[] }[]
  retry: number
}

const DISABLE_ANIMATIONS = `
  *, *::before, *::after { animation: none !important; transition: none !important; caret-color: transparent !important; }
`

// Third-party noise that is not actionable for this project.
const IGNORED_REQUEST = /(google-analytics|googletagmanager|logrocket|gravatar|sentry)/i
// Requests cancelled by the browser/app (navigation, reload, AbortSignal of resource()) are not failures.
// "Frame load interrupted": headless WebKit has no viewer for the poster PDF.
const ABORTED_REQUEST = /(ERR_ABORTED|cancelled|canceled|NS_BINDING_ABORTED|Frame load interrupted)/i

/**
 * Runs before any app script on every page load:
 * - onboarding tours (driver.js, TourService reads localStorage `tour.<id>`) are treated as already seen,
 *   so they don't cover the page in screenshots. Set SHOW_TOURS=1 to keep them.
 * - the theme starts in light mode unless the test switched it to dark via localStorage `darkMode`.
 */
export function initPage(opts: { hideTours: boolean }) {
  if (localStorage.getItem('darkMode') === null) localStorage.setItem('darkMode', 'false')
  if (!opts.hideTours) return
  const getItem = Storage.prototype.getItem
  Storage.prototype.getItem = function (key: string) {
    const value = getItem.call(this, key)
    return value === null && String(key).startsWith('tour.') ? '2000-01-01T00:00:00.000Z' : value
  }
}

export const test = base.extend<{ inspect: (route: RouteDef) => Promise<PageRecord> }>({
  inspect: async ({ page }, use, testInfo) => {
    const consoleErrors: string[] = []
    const pageErrors: string[] = []
    const failedRequests: PageRecord['failedRequests'] = []

    page.on('console', (msg) => {
      if (msg.type() === 'error') consoleErrors.push(msg.text().slice(0, 500))
    })
    page.on('pageerror', (err) => pageErrors.push(`${err.name}: ${err.message}`.slice(0, 500)))
    page.on('response', (res) => {
      if (res.status() >= 400 && !IGNORED_REQUEST.test(res.url()))
        failedRequests.push({ url: res.url(), status: res.status(), method: res.request().method() })
    })
    page.on('requestfailed', (req) => {
      const reason = req.failure()?.errorText ?? 'failed'
      if (!IGNORED_REQUEST.test(req.url()) && !ABORTED_REQUEST.test(reason))
        failedRequests.push({ url: req.url(), status: reason, method: req.method() })
    })
    await page.addInitScript(initPage, { hideTours: process.env['SHOW_TOURS'] !== '1' })

    await use((route) => inspectRoute(page, testInfo, route, { consoleErrors, pageErrors, failedRequests }))
  }
})

export { expect }

let discoveredIds: Record<string, string> | undefined

/** Ids written by the login setup (tests/auth.setup.ts), e.g. { OWN_EVENT_ID: '42' } */
function discovered(): Record<string, string> {
  if (!discoveredIds) {
    discoveredIds = fs.existsSync(IDS_FILE) ? JSON.parse(fs.readFileSync(IDS_FILE, 'utf8')) : {}
  }
  return discoveredIds!
}

function resolvePath(route: RouteDef): string | null {
  let result = route.path
  for (const [param, envVar] of Object.entries(route.params ?? {})) {
    const value = process.env[envVar] || discovered()[envVar]
    if (!value) return null
    result = result.replace(`:${param}`, encodeURIComponent(value))
  }
  return result
}

async function prepare(page: Page, route: RouteDef) {
  if (!route.prepare) return
  await route.prepare(page)
  await settle(page)
}

async function settle(page: Page) {
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
  // Wait until Material spinners / progress bars are gone (best effort)
  await page
    .locator('mat-progress-bar, mat-spinner, mat-progress-spinner, .loading')
    .first()
    .waitFor({ state: 'hidden', timeout: 10_000 })
    .catch(() => undefined)
  await page.evaluate(() => document.fonts?.ready)
  await page.waitForTimeout(300)
}

const MAX_SCROLL_SHOTS = 6

/**
 * Screenshot of the first screen plus one per further screen of the largest inner scroll container
 * (of the open dialog / sheet / menu, if there is one).
 * Returns the extra (scrolled) screenshot paths; the scroll position is reset afterwards.
 */
async function captureScreens(page: Page, file: string): Promise<string[]> {
  await page.screenshot({ path: file, fullPage: true })
  const info = await page.evaluate(() => {
    let best: Element | undefined
    let bestArea = 0
    const overlays = document.querySelectorAll('mat-dialog-container, mat-bottom-sheet-container, .mat-mdc-menu-panel')
    const overlay = overlays[overlays.length - 1]
    const candidates = overlay ? [overlay, ...Array.from(overlay.querySelectorAll('*'))] : Array.from(document.body.querySelectorAll('*'))
    for (const el of candidates) {
      const s = getComputedStyle(el)
      if (!['auto', 'scroll'].includes(s.overflowY) || el.scrollHeight <= el.clientHeight + 1) continue
      const area = el.clientWidth * el.clientHeight
      if (area > bestArea) [best, bestArea] = [el, area]
    }
    if (!best) return null
    best.setAttribute('data-e2e-scroller', '')
    return { scrollHeight: best.scrollHeight, clientHeight: best.clientHeight }
  })
  if (!info) return []
  const steps = Math.min(Math.ceil(info.scrollHeight / info.clientHeight) - 1, MAX_SCROLL_SHOTS)
  const extra: string[] = []
  for (let i = 1; i <= steps; i++) {
    await page.evaluate((top) => document.querySelector('[data-e2e-scroller]')!.scrollTo(0, top), i * info.clientHeight)
    await page.waitForTimeout(150)
    const shot = file.replace(/\.png$/, `.scroll${i}.png`)
    await page.screenshot({ path: shot })
    extra.push(shot)
  }
  await page.evaluate(() => {
    const el = document.querySelector('[data-e2e-scroller]')
    el?.scrollTo(0, 0)
    el?.removeAttribute('data-e2e-scroller')
  })
  return extra
}

async function inspectRoute(
  page: Page,
  testInfo: TestInfo,
  route: RouteDef,
  collected: Pick<PageRecord, 'consoleErrors' | 'pageErrors' | 'failedRequests'>
): Promise<PageRecord> {
  const app = testInfo.project.metadata['app'] as string
  const viewport = testInfo.project.metadata['viewport'] as string
  const resolved = resolvePath(route)
  test.skip(!resolved, `route ${route.name} needs ${Object.values(route.params ?? {}).join(', ')} (env, or found by the login setup)`)

  await route.before?.(page)
  await page.goto(resolved!)
  await settle(page)
  expect(new URL(page.url()).origin, 'left the app, session missing?').toBe(new URL(testInfo.project.use.baseURL!).origin)
  await page.addStyleTag({ content: DISABLE_ANIMATIONS })
  await prepare(page, route)

  const shotDir = path.join(RUN_DIR, 'screenshots', app, viewport)
  fs.mkdirSync(shotDir, { recursive: true })
  const light = path.join(shotDir, `${route.name}.png`)
  const lightScroll = await captureScreens(page, light)

  const isMobile = viewport.startsWith('mobile')
  const layoutFindings = await page.evaluate(collectLayoutFindings, {
    touchTargets: isMobile,
    viewportWidth: page.viewportSize()?.width ?? 0
  })

  const axe = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa']).analyze()
  const a11yViolations = axe.violations.map((v) => ({
    id: v.id,
    impact: v.impact,
    help: v.help,
    nodes: v.nodes.length,
    targets: v.nodes.slice(0, 5).map((n) => n.target.join(' '))
  }))

  let dark: string | undefined
  let darkScroll: string[] = []
  if (route.dark !== false) {
    // Switch via the app's own ThemeService preference, so the toggle icon etc. match the real dark mode.
    // Errors/requests during this reload are collected as well (on purpose: dark-mode-only bugs count).
    await page.evaluate(() => localStorage.setItem('darkMode', 'true'))
    await page.reload()
    await settle(page)
    await page.addStyleTag({ content: DISABLE_ANIMATIONS })
    await prepare(page, route)
    dark = path.join(shotDir, `${route.name}.dark.png`)
    darkScroll = await captureScreens(page, dark)
    await page.evaluate(() => localStorage.setItem('darkMode', 'false'))
  }

  const record: PageRecord = {
    app,
    viewport,
    route: route.name,
    path: resolved!,
    url: page.url(),
    title: await page.title(),
    viewportSize: page.viewportSize(),
    screenshots: {
      light: path.relative(RUN_DIR, light),
      dark: dark && path.relative(RUN_DIR, dark),
      lightScroll: lightScroll.map((p) => path.relative(RUN_DIR, p)),
      darkScroll: darkScroll.map((p) => path.relative(RUN_DIR, p))
    },
    ...collected,
    layoutFindings,
    a11yViolations,
    retry: testInfo.retry
  }

  const pagesDir = path.join(RUN_DIR, 'pages')
  fs.mkdirSync(pagesDir, { recursive: true })
  fs.writeFileSync(path.join(pagesDir, `${app}__${viewport}__${route.name}.json`), JSON.stringify(record, null, 2))
  await testInfo.attach('page-record', { body: JSON.stringify(record, null, 2), contentType: 'application/json' })

  return record
}

/** Standard assertions: soft, so one run collects every problem of a page. */
export function assertHealthy(record: PageRecord) {
  expect.soft(record.pageErrors, 'uncaught JS errors').toEqual([])
  expect.soft(record.consoleErrors, 'console errors').toEqual([])
  expect
    .soft(
      record.failedRequests.filter((r) => typeof r.status !== 'number' || r.status >= 500),
      'failed requests / 5xx'
    )
    .toEqual([])
  expect
    .soft(
      record.layoutFindings.filter((f) => f.type === 'horizontal-overflow'),
      'horizontal page overflow'
    )
    .toEqual([])
  expect
    .soft(
      record.a11yViolations.filter((v) => v.impact === 'critical'),
      'critical a11y violations'
    )
    .toEqual([])
}
