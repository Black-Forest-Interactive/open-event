import { defineConfig, devices, type Project } from '@playwright/test'
import path from 'node:path'

/**
 * E2E pipeline config: every app is run against every viewport.
 * Results land in RUN_DIR (one folder per run) so the Paperclip agents can pick them up.
 */
export const RUN_DIR = path.resolve(process.env.RUN_DIR ?? '../artifacts/local')
export const AUTH_DIR = path.resolve('.auth')

const apps = {
  portal: process.env.PORTAL_URL,
  admin: process.env.ADMIN_URL,
  external: process.env.EXTERNAL_URL
} as const
export type AppName = keyof typeof apps

const viewports: Record<string, Project['use']> = {
  'mobile-android': { ...devices['Pixel 7'] },
  'mobile-ios': { ...devices['iPhone 14'] },
  'tablet-portrait': { ...devices['iPad Mini'] },
  'tablet-landscape': { ...devices['iPad Mini landscape'] },
  'desktop-hd': { ...devices['Desktop Chrome'], viewport: { width: 1366, height: 768 } },
  'desktop-fhd': { ...devices['Desktop Chrome'], viewport: { width: 1920, height: 1080 } }
}

// Restrict via env, e.g. APPS=portal,admin VIEWPORTS=mobile-android,desktop-fhd
const appFilter = process.env.APPS?.split(',').map((s) => s.trim())
const viewportFilter = process.env.VIEWPORTS?.split(',').map((s) => s.trim()).filter(Boolean)

const enabledApps = (Object.keys(apps) as AppName[]).filter(
  (app) => apps[app] && (!appFilter || appFilter.includes(app))
)
const enabledViewports = Object.keys(viewports).filter((v) => !viewportFilter?.length || viewportFilter.includes(v))

const authApps = enabledApps.filter((app) => app !== 'external')

const projects: Project[] = authApps.map((app) => ({
  name: `setup-${app}`,
  testMatch: /auth\.setup\.ts/,
  use: { baseURL: apps[app], ...devices['Desktop Chrome'] },
  metadata: { app }
}))

for (const app of enabledApps) {
  for (const viewport of enabledViewports) {
    projects.push({
      name: `${app}-${viewport}`,
      testMatch: new RegExp(`${app}\\.spec\\.ts`),
      // the portal setup creates the shared event the external app shows
      dependencies: app !== 'external' ? [`setup-${app}`] : enabledApps.includes('portal') ? ['setup-portal'] : [],
      use: {
        ...viewports[viewport],
        baseURL: apps[app],
        storageState: app === 'external' ? undefined : path.join(AUTH_DIR, `${app}.json`)
      },
      metadata: { app, viewport }
    })
  }
}

export default defineConfig({
  testDir: './tests',
  outputDir: path.join(RUN_DIR, 'test-results'),
  fullyParallel: true,
  workers: Number(process.env.WORKERS ?? 4),
  retries: 1,
  timeout: 90_000,
  expect: { timeout: 10_000 },
  reporter: [
    ['list'],
    ['json', { outputFile: path.join(RUN_DIR, 'report.json') }],
    ['html', { outputFolder: path.join(RUN_DIR, 'html-report'), open: 'never' }]
  ],
  use: {
    actionTimeout: 15_000,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    locale: 'de-DE',
    timezoneId: 'Europe/Berlin',
    reducedMotion: 'reduce',
    ignoreHTTPSErrors: true
  },
  projects
})
