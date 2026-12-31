import { Group } from '../group'

export type VenueStatus = 'ACTIVE' | 'ARCHIVED'

export const VENUE_STATUS: VenueStatus[] = ['ACTIVE', 'ARCHIVED']

export interface Venue {
  id: number
  roomId: number
  name: string
  description: string
  status: VenueStatus
}

export interface VenueUsage {
  events: number
}

export interface VenueAccess {
  groups: Group[]
  locked: boolean
}

export class VenueChangeRequest {
  constructor(
    public name: string,
    public description: string,
    public status: VenueStatus
  ) {}
}
