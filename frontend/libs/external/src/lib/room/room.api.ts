export type PublicRoomRequestStatus = 'REQUESTED' | 'CONFIRMED' | 'REJECTED' | 'EXPIRED' | 'CANCELED'

export interface PublicRoomOccurrence {
  start: string
  finish: string
  available: boolean
}

export interface PublicRoomRequest {
  roomName: string
  siteName: string
  groupTitle: string
  requestedBy: string
  title: string
  status: PublicRoomRequestStatus
  reason: string
  expires: string
  occurrences: PublicRoomOccurrence[]
}
