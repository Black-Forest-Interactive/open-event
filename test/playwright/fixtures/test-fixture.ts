import AxeBuilder from '@axe-core/playwright'
import { expect, test as base, type Page, type TestInfo } from '@playwright/test'
import fs from 'node:fs'
import path from 'node:path'
import { RUN_DIR } from '../playwright.config'
import { collectLayoutFindings, type LayoutFinding } from './layout-checks'

export interface RouteDef {
  /** Stable, file-name safe name, e.g. "event-board" */
  name: string
  /** Path relative to the app base URL; `:id` placeholders are filled from `params` */
  path: string
  /** env var name per placeholder, e.g. { id: 'EVENT_ID' } — route is skipped if unset */
  params?: Record<string, string>
  /** Also capture a dark-mode screenshot (default true) */
  dark?: boolean
}

export interface PageRecord {
  app: string
  viewport: string
  route: string
  path: string
  url: string
  title: string
  viewportSize: { width: number; height: number } | null
  screenshots: { light: string; dark?: string }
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
const ABORTED_REQUEST = /(ERR_ABORTED|cancelled|canceled|NS_BINDING_ABORTED)/i

/**
 * Runs before any app script on every page load:
 * - onboarding tours (driver.js, TourService reads localStorage `tour.<id>`) are treated as already seen,
 *   so they don't cover the page in screenshots. Set SHOW_TOURS=1 to keep them.
 * - the theme starts in light mode unless the test switched it to dark via localStorage `darkMode`.
 */
function initPage(opts: { hideTours: boolean }) {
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

function resolvePath(route: RouteDef): string | null {
  let result = route.path
  for (const [param, envVar] of Object.entries(route.params ?? {})) {
    const value = process.env[envVar]
    if (!value) return null
    result = result.replace(`:${param}`, encodeURIComponent(value))
  }
  return result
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

async function inspectRoute(
  page: Page,
  testInfo: TestInfo,
  route: RouteDef,
  collected: Pick<PageRecord, 'consoleErrors' | 'pageErrors' | 'failedRequests'>
): Promise<PageRecord> {
  const app = testInfo.project.metadata['app'] as string
  const viewport = testInfo.project.metadata['viewport'] as string
  const resolved = resolvePath(route)
  test.skip(!resolved, `route ${route.name} needs env ${Object.values(route.params ?? {}).join(', ')}`)

  await page.goto(resolved!)
  await settle(page)
  await page.addStyleTag({ content: DISABLE_ANIMATIONS })

  const shotDir = path.join(RUN_DIR, 'screenshots', app, viewport)
  fs.mkdirSync(shotDir, { recursive: true })
  const light = path.join(shotDir, `${route.name}.png`)
  await page.screenshot({ path: light, fullPage: true })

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
  if (route.dark !== false) {
    // Switch via the app's own ThemeService preference, so the toggle icon etc. match the real dark mode.
    // Errors/requests during this reload are collected as well (on purpose: dark-mode-only bugs count).
    await page.evaluate(() => localStorage.setItem('darkMode', 'true'))
    await page.reload()
    await settle(page)
    await page.addStyleTag({ content: DISABLE_ANIMATIONS })
    dark = path.join(shotDir, `${route.name}.dark.png`)
    await page.screenshot({ path: dark, fullPage: true })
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
    screenshots: { light: path.relative(RUN_DIR, light), dark: dark && path.relative(RUN_DIR, dark) },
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
