export type RoomType = 'MEETING' | 'KIDS' | 'OTHER'
export type RoomStatus = 'ACTIVE' | 'ARCHIVED'
export type RoomBookingStatus = 'REQUESTED' | 'CONFIRMED' | 'REJECTED' | 'EXPIRED' | 'CANCELED'

export const ROOM_TYPES: RoomType[] = ['MEETING', 'KIDS', 'OTHER']
export const ROOM_STATUS: RoomStatus[] = ['ACTIVE', 'ARCHIVED']

export interface Room {
  id: number
  siteId: number
  name: string
  label: string
  floor: number | null
  capacity: number | null
  type: RoomType
  status: RoomStatus
  confirmationRequired: boolean
}

export class RoomChangeRequest {
  constructor(
    public name: string,
    public label: string,
    public floor: number | null,
    public capacity: number | null,
    public type: RoomType,
    public status: RoomStatus,
    public confirmationRequired: boolean
  ) {}
}
