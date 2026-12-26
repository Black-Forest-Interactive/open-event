import { DateTime } from 'luxon'

export interface EventGroup<T> {
  key: string
  label: string | undefined
  start: string
  end: string | undefined
  entries: T[]
}

export function groupEventsByPeriod<T extends { start: string; finish: string }>(entries: T[]): EventGroup<T>[] {
  const now = DateTime.now()
  const groups = new Map<string, EventGroup<T>>()
  for (const entry of entries) {
    const group = createGroup<T>(entry, now)
    const existing = groups.get(group.key)
    if (existing) existing.entries.push(entry)
    else groups.set(group.key, { ...group, entries: [entry] })
  }
  return Array.from(groups.values())
}

function createGroup<T extends { start: string; finish: string }>(entry: T, now: DateTime): EventGroup<T> {
  const start = DateTime.fromISO(entry.start)
  if (DateTime.fromISO(entry.finish) < now) return { key: 'past', label: 'event.board.group.past', start: entry.start, end: undefined, entries: [] }
  if (start <= now.endOf('week')) return createWeek('thisWeek', now)
  const next = now.plus({ weeks: 1 })
  if (start <= next.endOf('week')) return createWeek('nextWeek', next)
  return { key: start.toFormat('yyyy-MM'), label: undefined, start: entry.start, end: undefined, entries: [] }
}

function createWeek<T>(key: string, date: DateTime): EventGroup<T> {
  return { key, label: `event.board.group.${key}`, start: date.startOf('week').toISO() ?? '', end: date.endOf('week').toISO() ?? '', entries: [] }
}
