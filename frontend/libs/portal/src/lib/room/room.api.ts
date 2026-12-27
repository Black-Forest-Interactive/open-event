import { RoomBookingStatus, RoomType, ScheduleFrequency } from '@open-event/core'

export interface RoomGroupInfo {
  id: number
  title: string
}

export interface RoomInfo {
  id: number
  siteId: number
  siteName: string
  name: string
  label: string
  floor: number | null
  capacity: number | null
  type: RoomType
  confirmationRequired: boolean
  groups: RoomGroupInfo[]
  canManage: boolean
}

export interface RoomBookingInfo {
  id: number
  roomId: number
  roomName: string
  siteName: string
  group: RoomGroupInfo
  seriesId: number | null
  title: string
  start: string
  finish: string
  status: RoomBookingStatus
  reason: string
  canCancel: boolean
}

export interface RoomBookingOccurrence {
  start: string
  finish: string
  available: boolean
}

export interface RoomRequestInfo {
  bookingId: number
  seriesId: number | null
  roomId: number
  roomName: string
  siteName: string
  group: RoomGroupInfo
  requestedBy: string
  title: string
  created: string
  expires: string
  occurrences: RoomBookingOccurrence[]
}

export class RoomBookingChangeRequest {
  constructor(
    public title: string,
    public start: string,
    public finish: string
  ) {}
}

export class RoomBookingSeriesChangeRequest {
  constructor(
    public title: string,
    public start: string,
    public finish: string,
    public frequency: ScheduleFrequency,
    public validUntil: string
  ) {}
}
