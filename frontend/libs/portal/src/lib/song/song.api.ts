import { Reference } from '@open-event/core'

export interface SongInfo {
  id: number
  siteId: number
  title: string
  author: string
  key: string | null
  meter: string | null
  tempo: number | null
  duration: number | null
  tags: string[]
  references: Reference[]
  lastSung: string | null
  canManage: boolean
}

export interface SongUsageInfo {
  songId: number
  count: number
}

export interface SongSiteInfo {
  id: number
  name: string
  canManage: boolean
  folders: Reference[]
}

export interface SongChangeRequest {
  title: string
  author: string
  key: string | null
  meter: string | null
  tempo: number | null
  duration: number | null
  tags: string[]
}
