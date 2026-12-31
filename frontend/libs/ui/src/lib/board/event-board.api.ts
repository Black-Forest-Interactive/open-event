export interface EventBoardEntry {
  id: string
  link: string
  title: string
  shortText: string
  owner: string
  start: string
  finish: string
  hasLocation: boolean
  city: string
  street?: string
  categories: string[]
  audiences: string[]
  tags: string[]
  featured: boolean
  status: string | undefined
  isRegistered: boolean
  bookmarked?: boolean
  maxGuestAmount: number
  remainingSpace: number
  hasSpaceLeft: boolean
  tickets?: EventBoardTickets
  participation?: 'CONFIRMED' | 'REQUESTED' | 'WAITING_LIST'
  cancelable?: boolean
}

export interface EventBoardTickets {
  count: number
  link: string
}

export interface FilterItem {
  id: number
  name: string
  iconUrl?: string
}
