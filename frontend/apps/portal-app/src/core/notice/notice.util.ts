import { NoticeCategory, NoticeKind } from '@open-event/core'
import { NoticeInfo } from '@open-event/portal'
import { DateTime } from 'luxon'

export const NOTICE_CATEGORIES: { key: NoticeCategory; icon: string }[] = [
  { key: 'GIVE_AWAY', icon: 'redeem' },
  { key: 'HOUSEHOLD', icon: 'chair' },
  { key: 'CHILDREN', icon: 'child_care' },
  { key: 'HELP', icon: 'handshake' },
  { key: 'HOUSING', icon: 'home' },
  { key: 'RIDE', icon: 'directions_car' },
  { key: 'OTHER', icon: 'category' }
]

export function getCategoryIcon(category: NoticeCategory): string {
  return NOTICE_CATEGORIES.find((c) => c.key === category)?.icon ?? 'category'
}

export function filterNotices(notices: NoticeInfo[], query: string, kind?: NoticeKind, category?: NoticeCategory, siteId?: number): NoticeInfo[] {
  const words = query.toLowerCase().split(/\s+/).filter(Boolean)
  return notices.filter((notice) => {
    const text = [notice.title, notice.description, notice.place].join(' ').toLowerCase()
    return (!siteId || notice.siteId === siteId) && (!kind || notice.kind === kind) && (!category || notice.category === category) && words.every((word) => text.includes(word))
  })
}

export function getDaysLeft(expires: string | null, now = DateTime.now()): number {
  return expires ? Math.max(0, Math.ceil(DateTime.fromISO(expires).diff(now, 'days').days)) : 0
}

export function getAge(date: string, now = DateTime.now()): number {
  return Math.max(0, Math.round(now.startOf('day').diff(DateTime.fromISO(date).startOf('day'), 'days').days))
}
