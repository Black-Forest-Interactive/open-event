export type VenueLayoutBlockType = 'SEATED' | 'STANDING' | 'STAGE'
export type VenueLayoutSeatType = 'BOOKABLE' | 'WHEELCHAIR' | 'USHER' | 'BLOCKED'

export const VENUE_LAYOUT_SEAT_TYPES: VenueLayoutSeatType[] = ['BOOKABLE', 'WHEELCHAIR', 'USHER', 'BLOCKED']

export interface VenueLayout {
  id: number
  venueId: number
  name: string
  defaultLayout: boolean
  floorUrl: string
  floorOpacity: number | null
  floorScale: number | null
  floorX: number | null
  floorY: number | null
}

export interface VenueLayoutSeat {
  id: number
  rowLabel: string
  seatNumber: number
  type: VenueLayoutSeatType
  posX: number | null
  posY: number | null
}

export interface VenueLayoutBlock {
  id: number
  type: VenueLayoutBlockType
  name: string
  capacity: number | null
  accessible: boolean
  posX: number | null
  posY: number | null
  width: number | null
  height: number | null
  rotation: number
  seats: VenueLayoutSeat[]
}

export interface VenueLayoutPlan {
  layout: VenueLayout
  blocks: VenueLayoutBlock[]
}

export interface VenueLayoutSeatChangeRequest extends Omit<VenueLayoutSeat, 'id'> {
  id: number | null
}

export interface VenueLayoutBlockChangeRequest extends Omit<VenueLayoutBlock, 'id' | 'seats'> {
  id: number | null
  seats: VenueLayoutSeatChangeRequest[]
}

export interface VenueLayoutChangeRequest extends Omit<VenueLayout, 'id' | 'venueId' | 'defaultLayout'> {
  blocks: VenueLayoutBlockChangeRequest[]
}
