import { Reference } from '@open-event/core'

export type WorshipStatus = 'ACTIVE' | 'CANCELED'

export interface WorshipSongInfo {
  id: number
  title: string
  author: string
  key: string | null
  meter: string | null
  tempo: number | null
  references: Reference[]
}

export interface WorshipItemInfo {
  id: number
  title: string
  time: string
  preparation: boolean
  minutes: number | null
  key: string | null
  personId: number | null
  who: string
  ownWho: string
  note: string
  technique: string
  song: WorshipSongInfo | null
}

export interface WorshipPersonInfo {
  id: number
  task: string
  accountId: number | null
  name: string
}

export interface WorshipTeamInfo {
  groupId: number
  title: string
  appointmentId: number
}

export interface WorshipSiteInfo {
  id: number
  name: string
  canManage: boolean
}

export interface WorshipEntryInfo {
  id: number
  siteId: number
  title: string
  theme: string
  start: string
  status: WorshipStatus
  items: number
  canManage: boolean
}

export interface WorshipPersonChangeRequest {
  id: number | null
  task: string
  accountId: number | null
  name: string
}

export interface WorshipChangeRequest {
  title: string
  start: string
  theme: string
  special: string
  offering: string
  people: WorshipPersonChangeRequest[]
  copyFrom: number | null
}

export interface WorshipRecipient {
  email: string
  name: string
}

export interface WorshipSettings {
  sendDays: number | null
  sendTime: string
  recipients: WorshipRecipient[]
}

export interface WorshipInfo {
  id: number
  siteId: number
  title: string
  theme: string
  special: string
  offering: string
  start: string
  finish: string
  minutes: number
  status: WorshipStatus
  sent: string | null
  changedSinceSent: boolean
  people: WorshipPersonInfo[]
  teams: WorshipTeamInfo[]
  items: WorshipItemInfo[]
  canManage: boolean
  canEditSongs: boolean
  canSelectSongs: boolean
}

export interface ProgramItemChangeRequest {
  songId: number | null
  title: string
  key: string | null
  start: string | null
  minutes: number | null
  personId: number | null
  who: string
  note: string
  technique: string
}
