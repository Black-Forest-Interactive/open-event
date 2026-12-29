import { AccountInfo, RoomBookingStatus } from '@open-event/core'

export type AppointmentStatus = 'ACTIVE' | 'CANCELED'

export type AppointmentAnswer = 'OPEN' | 'YES' | 'MAYBE' | 'NO'

export type AppointmentReminder = 'NONE' | 'HOURS_2' | 'DAY_1' | 'WEEK_1'

export const APPOINTMENT_REMINDERS: AppointmentReminder[] = ['NONE', 'HOURS_2', 'DAY_1', 'WEEK_1']

export interface GroupAppointmentRoomInfo {
  id: number
  name: string
  label: string
  bookingId: number
  status: RoomBookingStatus
}

export interface GroupAppointmentInfo {
  id: number
  groupId: number
  title: string
  message: string
  start: string
  finish: string
  location: string
  room: GroupAppointmentRoomInfo | null
  needed: number | null
  respondUntil: string | null
  maybeAllowed: boolean
  askAgain: boolean
  reminder: AppointmentReminder
  status: AppointmentStatus
  invitedBy: AccountInfo | null
  allMembers: boolean
  yes: number
  maybe: number
  no: number
  open: number
  askable: number
  ownAnswer: AppointmentAnswer | null
  ownReminder: AppointmentReminder | null
  canAnswer: boolean
  canManage: boolean
}

export interface GroupAppointmentAnswerInfo {
  account: AccountInfo
  answer: AppointmentAnswer
  answered: string | null
}

export interface AppointmentChangeRequest {
  title: string
  message: string
  start: string
  finish: string
  location: string
  needed: number | null
  respondUntil: string | null
  maybeAllowed: boolean
  askAgain: boolean
  reminder: AppointmentReminder
}

export interface GroupAppointmentChangeRequest {
  appointment: AppointmentChangeRequest
  allMembers: boolean
  accountIds: number[]
  roomId: number | null
}

export interface AppointmentAnswerRequest {
  answer: AppointmentAnswer
  reminder: AppointmentReminder | null
}
