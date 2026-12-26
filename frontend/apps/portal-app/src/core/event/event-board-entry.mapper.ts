import { EventSearchEntry } from '@open-event/core'
import { AccountDisplayNamePipe, EventBoardEntry } from '@open-event/ui'

export function toEventBoardEntry(entry: EventSearchEntry, basePath = '/event/details'): EventBoardEntry {
  return {
    id: String(entry.id),
    link: `${basePath}/${entry.id}`,
    title: entry.title,
    shortText: entry.shortText,
    owner: new AccountDisplayNamePipe().transform(entry.owner),
    start: entry.start,
    finish: entry.finish,
    hasLocation: entry.hasLocation,
    city: entry.city,
    street: `${entry.street ?? ''} ${entry.streetNumber ?? ''}`.trim(),
    categories: entry.categories,
    audiences: entry.audiences,
    tags: entry.tags,
    featured: entry.featured,
    status: entry.status,
    isRegistered: entry.participatingEvent,
    bookmarked: entry.bookmarked,
    maxGuestAmount: entry.maxGuestAmount,
    remainingSpace: entry.remainingSpace,
    hasSpaceLeft: entry.hasSpaceLeft
  }
}
