import { AccountInfo, Reference, Responsibility } from '@open-event/core'
import { AppointmentAnswer, AppointmentStatus } from '../group/group-appointment.api'
import { WorshipSongInfo } from '../worship/worship.api'

export interface KidsRoomInfo {
  id: number
  name: string
  label: string
}

export interface KidsGroupInfo {
  groupId: number
  title: string
  minAge: number
  maxAge: number
  room: KidsRoomInfo | null
  responsibilities: Responsibility[]
  next: KidsDayInfo | null
  member: boolean
  canRead: boolean
  canManage: boolean
}

export interface KidsAssignmentInfo {
  id: number
  responsibility: Responsibility | null
  account: AccountInfo | null
  name: string
  amount: number
  declined: boolean
  notified: boolean
  absent: boolean
}

export interface KidsAssignmentChangeRequest {
  responsibilityId: number | null
  accountId: number | null
  name: string
  amount: number
}

export interface KidsServiceInfo {
  appointmentId: number
  start: string
  finish: string
  needed: number | null
  status: AppointmentStatus
  children: number | null
  assignments: KidsAssignmentInfo[]
}

export interface KidsDayInfo {
  id: number
  date: string
  theme: string
  program: string
  note: string
  canceled: boolean
  services: KidsServiceInfo[]
  references: Reference[]
}

export interface KidsStaffingInfo {
  groupId: number
  dayId: number
  date: string
  appointmentId: number
  start: string
  status: AppointmentStatus
  needed: number | null
  assigned: number
  available: number
}

export interface KidsGroupChangeRequest {
  minAge: number
  maxAge: number
  roomId: number | null
  responsibilityIds: number[]
}

export interface KidsServiceChangeRequest {
  start: string
  finish: string
  needed: number | null
}

export interface KidsDayPlanRequest {
  from: string
  until: string
  services: KidsServiceChangeRequest[]
}

export interface KidsDayChangeRequest {
  theme: string
  program: string
  note: string
}

export interface KidsPollRequest {
  from: string
  until: string
  respondUntil: string
}

export interface KidsPollAnswerInfo {
  account: AccountInfo
  answer: AppointmentAnswer
  assigned: boolean
  absent: boolean
}

export interface KidsPollServiceInfo {
  dayId: number
  date: string
  theme: string
  appointmentId: number
  start: string
  finish: string
  needed: number | null
  respondUntil: string | null
  ownAnswer: AppointmentAnswer | null
  canAnswer: boolean
  ownAssigned: boolean
  ownAbsent: boolean
  asked: boolean
  answers: KidsPollAnswerInfo[]
}

export interface KidsPollInfo {
  title: string
  services: KidsPollServiceInfo[]
  askable: number
  unnotified: number
  canManage: boolean
}

export interface KidsMusicSiteInfo {
  id: number
  name: string
}

export interface KidsMusicTeamInfo {
  id: number
  title: string
}

export interface KidsMusicMemberInfo {
  account: AccountInfo
  role: 'LEADER' | 'HOST' | 'MEMBER'
  responsibilities: Responsibility[]
}

export interface KidsMusicDayInfo {
  date: string
  songs: WorshipSongInfo[]
  text: string
}

export interface KidsMusicUsageInfo {
  songId: number
  title: string
  count: number
  lastSung: string
}

export interface KidsMusicSettings {
  groupId: number | null
  sendDays: number | null
  sendTime: string
}

export interface KidsMusicInfo {
  site: KidsMusicSiteInfo
  team: KidsMusicTeamInfo | null
  members: KidsMusicMemberInfo[]
  recipients: number
  days: KidsMusicDayInfo[]
  usage: KidsMusicUsageInfo[]
  settings: KidsMusicSettings | null
  teams: KidsMusicTeamInfo[]
  canManage: boolean
  canSelectSongs: boolean
}
