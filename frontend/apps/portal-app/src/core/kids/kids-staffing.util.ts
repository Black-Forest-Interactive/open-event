import { KidsGroupInfo, KidsStaffingInfo } from '@open-event/portal'
import { DateTime } from 'luxon'

export type StaffingState = 'ok' | 'low' | 'none' | 'neutral' | 'canceled'

export interface StaffingCell {
  entry: KidsStaffingInfo
  state: StaffingState
}

export interface StaffingRow {
  start: string
  cells: (StaffingCell | undefined)[]
}

export interface StaffingGap {
  date: string
  missing: number
  empty: { title: string; start: string }[]
  entry: KidsStaffingInfo | undefined
}

export function getState({ status, needed, assigned }: KidsStaffingInfo): StaffingState {
  if (status === 'CANCELED') return 'canceled'
  if (!needed) return 'neutral'
  if (assigned >= needed) return 'ok'
  return assigned > 0 ? 'low' : 'none'
}

export function toStaffingRows(entries: KidsStaffingInfo[], groups: KidsGroupInfo[]): StaffingRow[] {
  const starts = [...new Set(entries.map((e) => e.start))].sort()
  return starts.map((start) => ({
    start,
    cells: groups.map((group) => {
      const own = entries.filter((e) => e.start === start && e.groupId === group.groupId)
      const entry = own.find((e) => e.status === 'ACTIVE') ?? own[0]
      return entry && { entry, state: getState(entry) }
    })
  }))
}

export function findGap(entries: KidsStaffingInfo[], groups: KidsGroupInfo[], now: DateTime): StaffingGap | undefined {
  const open = entries.filter((e) => ['low', 'none'].includes(getState(e)) && DateTime.fromISO(e.start) > now)
  const date = open.map((e) => e.date).sort()[0]
  if (!date) return undefined
  const gaps = open.filter((e) => e.date === date)
  const find = (e: KidsStaffingInfo) => groups.find((g) => g.groupId === e.groupId)
  return {
    date,
    missing: gaps.reduce((sum, e) => sum + (e.needed ?? 0) - e.assigned, 0),
    empty: gaps.filter((e) => e.assigned === 0).map((e) => ({ title: find(e)?.title ?? '', start: e.start })),
    entry: gaps.find((e) => find(e)?.canManage) ?? gaps.find((e) => find(e)?.member)
  }
}
