import { NoticeCategory, NoticeKind } from '@open-event/core'
import { NoticeInfo } from '@open-event/portal'
import { DateTime } from 'luxon'
import { filterNotices, getAge, getCategoryIcon, getDaysLeft, NOTICE_CATEGORIES } from './notice.util'

describe('notice util', () => {
  const notice = (id: number, title: string, kind: NoticeKind = 'OFFER', category: NoticeCategory = 'OTHER', siteId = 1) =>
    ({ id, siteId, title, description: 'Eiche', place: 'Weststadt', kind, category }) as NoticeInfo
  const notices = [notice(1, 'Esstisch', 'OFFER', 'HOUSEHOLD'), notice(2, 'Babysitter', 'SEARCH', 'HELP', 2)]
  const now = DateTime.fromISO('2026-03-10T12:00:00')

  it('filters by all words, kind and category', () => {
    const ids = (...args: [string, NoticeKind?, NoticeCategory?, number?]) => filterNotices(notices, ...args).map((n) => n.id)
    expect(ids('')).toEqual([1, 2])
    expect(ids('eiche TISCH')).toEqual([1])
    expect(ids('weststadt', 'SEARCH')).toEqual([2])
    expect(ids('', undefined, 'HOUSEHOLD')).toEqual([1])
    expect(ids('tisch', 'SEARCH')).toEqual([])
    expect(ids('', undefined, undefined, 2)).toEqual([2])
  })

  it('counts the days left and the age', () => {
    expect(getDaysLeft('2026-03-12T13:00:00', now)).toBe(3)
    expect(getDaysLeft('2026-03-01T13:00:00', now)).toBe(0)
    expect(getDaysLeft(null, now)).toBe(0)
    expect(getAge('2026-03-10T01:00:00', now)).toBe(0)
    expect(getAge('2026-03-08T23:00:00', now)).toBe(2)
  })

  it('knows an icon for every category', () => {
    expect(NOTICE_CATEGORIES.map((c) => c.key).sort()).toEqual(['CHILDREN', 'GIVE_AWAY', 'HELP', 'HOUSEHOLD', 'HOUSING', 'OTHER', 'RIDE'])
    expect(getCategoryIcon('RIDE')).toBe('directions_car')
  })
})
