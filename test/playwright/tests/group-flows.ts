import { expect, type Page } from '@playwright/test'

/** Home groups in the portal: seeding steps of the login setup and page states for the screenshots. */

export interface GroupSeed {
  title: string
  shortText: string
}

export const GROUP: GroupSeed = { title: 'Hauskreis Lindenstraße', shortText: 'Zusammen Bibel lesen, essen und das Leben teilen.' }
export const OPEN_GROUP: GroupSeed = { title: 'Familienkreis Sonnenhof', shortText: 'Für Familien mit kleinen Kindern.' }

const CHAT_URL = 'https://threema.group/join#test'
const NEWS = 'Adventsabend am 22.'
const REFERENCE = 'Bibelleseplan 2027'
const NOTE = 'Ich würde gern mal vorbeikommen.'

/** Id of the user's own group with this title, so that repeated runs do not add the same group again. */
export async function findOwnGroup(page: Page, title: string): Promise<string | undefined> {
  await open(page, '/group')
  const searched = page.waitForResponse((res) => res.request().method() === 'POST' && res.url().includes('/portal/group/search') && res.request().postDataJSON()?.ownGroups === true)
  await page.getByRole('button', { name: /^(meine hauskreise|my home groups)$/i }).click()
  const entries: { id: string | number; title: string }[] = (await (await searched).json()).result.content
  const ids = entries.filter((e) => e.title === title).map((e) => Number(e.id))
  return ids.length ? String(Math.min(...ids)) : undefined
}

/** Creates a group with meeting, area, properties and chat; returns its id. */
export async function createGroup(page: Page, data: GroupSeed): Promise<string> {
  await open(page, '/group/create')
  await page.locator('input[formcontrolname="title"]').fill(data.title)
  await page.locator('textarea[formcontrolname="shortText"]').fill(data.shortText)
  await page.locator('textarea[formcontrolname="longText"]').fill('Wir sind ein bunter Haufen.\nNeue sind herzlich willkommen.')

  await page.locator('mat-datepicker-toggle button').first().click()
  const calendar = page.locator('mat-calendar')
  await calendar.locator('.mat-calendar-next-button').click()
  await calendar.locator('.mat-calendar-body-cell').filter({ hasText: /^\s*15\s*$/ }).click()
  await expect(calendar).toBeHidden()

  await page.locator('mat-select[formcontrolname="areaId"]').click()
  await page.locator('mat-option').first().click()
  await page.getByRole('group', { name: 'Gemeinschaft' }).getByRole('button', { name: '4' }).click()

  await page.getByRole('button', { name: /chat hinzufügen|add chat/i }).click()
  await page.locator('mat-select[formcontrolname="type"]').click()
  await page.locator('mat-option').filter({ hasText: 'Threema' }).click()
  await page.locator('input[formcontrolname="name"]').fill('Threema-Gruppe')
  await page.locator('input[formcontrolname="url"]').fill(CHAT_URL)

  await page.locator('button[type="submit"]').click()
  await page.waitForURL(/\/group\/details\/\d+/)
  await expect(page.getByRole('heading', { name: data.title })).toBeVisible()
  await expect(page.locator(`portal-group-channels a[href="${CHAT_URL}"]`)).toBeVisible()
  return /\/group\/details\/(\d+)/.exec(page.url())![1]
}

/** The search index is refreshed with a delay, so the board is reloaded until the group shows up. */
export async function expectOnBoard(page: Page, title: string) {
  await expect(async () => {
    await open(page, '/group')
    await expect(page.getByText(title).first()).toBeVisible({ timeout: 2_000 })
  }).toPass({ timeout: 30_000 })
}

/** Asks to join as a visitor who only sees that there is a chat, not its link. */
export async function requestToJoin(page: Page, groupId: string) {
  await open(page, `/group/details/${groupId}`)
  await expect(page.getByText(/es gibt einen gruppenchat|there is a group chat/i)).toBeVisible()
  await expect(page.locator(`a[href="${CHAT_URL}"]`)).toHaveCount(0)
  const join = page.locator('portal-group-join')
  await join.locator('textarea').fill(NOTE)
  await join.getByRole('button', { name: /kennenlernen anfragen|ask to join/i }).click()
  await expect(join.getByRole('button', { name: /anfrage zurückziehen|withdraw request/i })).toBeVisible()
}

/** Leader: accepts the request, publishes news and adds a link. */
export async function leadGroup(page: Page, groupId: string) {
  await open(page, `/group/details/${groupId}`)
  await expect(page.getByText(NOTE)).toBeVisible()
  await page.getByRole('button', { name: /^(annehmen|accept)$/i }).click()
  await expect(page.getByText(NOTE)).toHaveCount(0)

  const news = page.locator('portal-group-announcements')
  await news.locator('input').fill(NEWS)
  await news.locator('textarea').fill('Nächsten Dienstag fällt aus.')
  await news.getByRole('button', { name: /veröffentlichen|publish/i }).click()
  await expect(news.locator('article').filter({ hasText: NEWS })).toBeVisible()

  const references = page.locator('portal-group-references')
  await references.getByRole('button', { name: /link hinzufügen|add link/i }).click()
  await references.locator('input[formcontrolname="title"]').fill(REFERENCE)
  await references.locator('input[formcontrolname="url"]').fill('https://example.org/plan')
  await references.locator('button[type="submit"]').click()
  await expect(references.getByText(REFERENCE)).toBeVisible()
}

/** Leader: makes the other member a host and gives them a responsibility. */
export async function assignRole(page: Page, groupId: string) {
  await open(page, `/group/members/${groupId}`)
  // the only leader cannot be changed, so the last edit button is the one of the new member
  await openMemberEdit(page)
  await page.getByRole('button', { name: /^(gastgeber|host)$/i }).click()
  await expect(page.locator('.choice-chip[aria-pressed="true"]').first()).toHaveText(/gastgeber|host/i)
  const praise = page.locator('.choice-chip').filter({ hasText: 'Lobpreis' })
  await expect(praise).toBeEnabled()
  await praise.click()
  await expect(praise).toHaveAttribute('aria-pressed', 'true')
}

/** The new member sees chat, news and links, but cannot change news and links. */
export async function expectMemberView(page: Page, groupId: string) {
  await open(page, `/group/details/${groupId}`)
  await expect(page.locator(`portal-group-channels a[href="${CHAT_URL}"]`)).toBeVisible()
  await expect(page.locator('portal-group-announcements article').filter({ hasText: NEWS })).toBeVisible()
  await expect(page.locator('portal-group-announcements textarea')).toHaveCount(0)
  await expect(page.locator('portal-group-references').getByText(REFERENCE)).toBeVisible()
  await expect(page.locator('portal-group-references button')).toHaveCount(0)
}

export async function openMemberEdit(page: Page) {
  await page.locator('button[aria-expanded="false"]').filter({ has: page.locator('mat-icon:text-is("edit")') }).last().click()
  await expect(page.locator('.choice-chip').first()).toBeVisible()
}

/** Only with a local Mailpit (MAILPIT_URL): the mails are sent every 10 seconds. */
export async function expectMails(page: Page, subjects: string[]) {
  const url = process.env['MAILPIT_URL']
  if (!url) return
  await expect(async () => {
    const response = await page.request.get(`${url}/api/v1/messages?limit=200`)
    const received = (await response.json()).messages.map((m: { Subject: string }) => m.Subject)
    for (const subject of subjects) expect(received).toContain(subject)
  }).toPass({ timeout: 40_000 })
}

async function open(page: Page, url: string) {
  await page.goto(url)
  await page.waitForLoadState('networkidle', { timeout: 20_000 }).catch(() => undefined)
}
