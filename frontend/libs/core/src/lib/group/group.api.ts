import { Property } from '../property'

export type GroupType = 'HOME' | 'TEAM' | 'KIDS'
export type GroupStatus = 'DRAFT' | 'ACTIVE' | 'CANCELED' | 'ENDED'

export type GroupAvailability = 'OPEN' | 'FULL' | 'CLOSED'

export const GROUP_STATUS: GroupStatus[] = ['DRAFT', 'ACTIVE', 'CANCELED', 'ENDED']

export interface Group {
  id: number
  type: GroupType
  title: string
  shortText: string
  longText: string
  status: GroupStatus
  areaId: number
  openForRequests: boolean
  maxMembers: number | null
}

export interface GroupProperty {
  property: Property
  value: string
}

export class GroupChangeRequest {
  constructor(
    public type: GroupType,
    public title: string,
    public shortText: string,
    public longText: string,
    public status: GroupStatus,
    public areaId: number,
    public categoryIds: number[],
    public audienceIds: number[],
    public properties: Record<number, string>,
    public openForRequests: boolean,
    public maxMembers: number | null
  ) {}
}
