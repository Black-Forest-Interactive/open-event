import { KidsGroupInfo, KidsStaffingInfo } from '@open-event/portal'
import { DateTime } from 'luxon'
import { findGap, toStaffingRows } from './kids-staffing.util'

const group = (groupId: number, member: boolean, canManage = false) => ({ groupId, title: `G${groupId}`, member, canManage }) as KidsGroupInfo
const entry = (groupId: number, start: string, needed: number | null, assigned: number, status: KidsStaffingInfo['status'] = 'ACTIVE'): KidsStaffingInfo => ({
  groupId,
  dayId: groupId,
  date: start.slice(0, 10),
  appointmentId: groupId,
  start,
  status,
  needed,
  assigned,
  available: 0
})

describe('kids staffing', () => {
  const first = '2027-01-10T09:30:00'
  const second = '2027-01-10T11:30:00'
  const groups = [group(1, false), group(2, true)]
  const now = DateTime.fromISO('2027-01-08')

  it('has one row per service and one cell per group', () => {
    const rows = toStaffingRows([entry(2, second, 2, 2), entry(1, first, 2, 1), entry(2, first, 2, 0), entry(1, second, 2, 0, 'CANCELED')], groups)
    expect(rows.map((r) => [r.start, ...r.cells.map((c) => c?.state)])).toEqual([
      [first, 'low', 'none'],
      [second, 'canceled', 'ok']
    ])
  })

  it('prefers the active service when another one was canceled at the same time', () => {
    const [row] = toStaffingRows([entry(1, first, 2, 0, 'CANCELED'), entry(1, first, null, 1)], groups)
    expect(row.cells.map((c) => c?.state)).toEqual(['neutral', undefined])
  })

  it('finds the next day with missing helpers', () => {
    const entries = [entry(1, first, 2, 0), entry(2, second, 3, 1), entry(1, '2027-01-17T09:30:00', 2, 0)]
    const gap = findGap(entries, groups, now)
    expect([gap?.date, gap?.missing, gap?.empty, gap?.entry?.groupId]).toEqual(['2027-01-10', 4, [{ title: 'G1', start: first }], 2])
    expect(findGap(entries, groups, DateTime.fromISO('2027-01-11'))?.date).toBe('2027-01-17')
    expect(findGap(entries, groups, DateTime.fromISO('2027-01-11'))?.entry).toBeUndefined()
    expect(findGap([entry(1, first, 2, 2), entry(2, first, null, 0), entry(2, second, 2, 0, 'CANCELED')], groups, now)).toBeUndefined()
  })
})
