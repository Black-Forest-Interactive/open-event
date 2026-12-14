import { expect, test as setup } from '@playwright/test'
import fs from 'node:fs'
import path from 'node:path'
import { AUTH_DIR } from '../playwright.config'

/**
 * Logs the test user in through the Keycloak login page once per app and stores the
 * session (Keycloak SSO cookies + app storage) for all viewport projects of that app.
 */
setup('login', async ({ page }, testInfo) => {
  const app = testInfo.project.metadata['app'] as string
  const prefix = app.toUpperCase()
  const user = process.env[`${prefix}_TEST_USER`] ?? process.env['TEST_USER']
  const password = process.env[`${prefix}_TEST_PASSWORD`] ?? process.env['TEST_PASSWORD']
  if (!user || !password) throw new Error(`TEST_USER/TEST_PASSWORD (or ${prefix}_TEST_*) not set`)

  await page.goto('/')
  await page.locator('#username').fill(user)
  await page.locator('#password').fill(password)
  await page.locator('#kc-login').click()

  const baseURL = testInfo.project.use.baseURL!
  await page.waitForURL((url) => url.href.startsWith(baseURL), { timeout: 30_000 })
  await page.waitForLoadState('networkidle')
  await expect(page.locator('#kc-login')).toHaveCount(0)

  fs.mkdirSync(AUTH_DIR, { recursive: true })
  await page.context().storageState({ path: path.join(AUTH_DIR, `${app}.json`) })
})
