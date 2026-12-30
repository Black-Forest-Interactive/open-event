import { AccountInfo } from '@open-event/core'
import { WorshipEntryInfo, WorshipPersonChangeRequest, WorshipPersonInfo, WorshipSettings } from '@open-event/portal'
import { DateTime } from 'luxon'

export const PAST_DAYS = 90
const MAX_OPTIONS = 8

export interface PersonOption {
  id: number
  name: string
}

export type PersonValue = PersonOption | string

export function getUpcoming(entries: WorshipEntryInfo[], today: string): WorshipEntryInfo[] {
  return entries.filter((e) => e.start.slice(0, 10) >= today)
}

export function getPast(entries: WorshipEntryInfo[], today: string): WorshipEntryInfo[] {
  return entries.filter((e) => e.start.slice(0, 10) < today).reverse()
}

export function getNextSunday(day: DateTime): DateTime {
  return day.startOf('day').plus({ days: 7 - (day.weekday % 7) })
}

export function getCopyDate(start: string, today: DateTime): DateTime {
  const next = DateTime.fromISO(start).startOf('day').plus({ weeks: 1 })
  return next >= today.startOf('day') ? next : getNextSunday(today)
}

export function getDue(start: string, settings: WorshipSettings): DateTime | undefined {
  if (settings.sendDays === null) return undefined
  const day = DateTime.fromISO(start).minus({ days: settings.sendDays }).toISODate()
  return DateTime.fromISO(`${day}T${settings.sendTime}`)
}

export function toPersonOptions(accounts: AccountInfo[]): PersonOption[] {
  return accounts.map((a) => ({ id: a.id, name: a.firstName && a.lastName ? `${a.firstName} ${a.lastName}` : a.name }))
}

export function filterPersonOptions(options: PersonOption[], value: PersonValue): PersonOption[] {
  const query = getPersonName(value).trim().toLowerCase()
  return options.filter((o) => o.name.toLowerCase().includes(query)).slice(0, MAX_OPTIONS)
}

export function getPersonName(value: PersonValue | null): string {
  return typeof value === 'string' ? value : (value?.name ?? '')
}

export function toPersonValue(person: WorshipPersonInfo): PersonValue {
  return person.accountId ? { id: person.accountId, name: person.name } : person.name
}

export function toPersonRequest(id: number | null, task: string, value: PersonValue): WorshipPersonChangeRequest {
  if (typeof value === 'string') return { id, task: task.trim(), accountId: null, name: value.trim() }
  return { id, task: task.trim(), accountId: value.id, name: '' }
}
