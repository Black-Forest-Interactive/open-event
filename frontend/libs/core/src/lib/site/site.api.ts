import { Group } from '../group'
import { AddressChangeRequest } from '../address'

export type SiteStatus = 'ACTIVE' | 'ARCHIVED'

export const SITE_STATUS: SiteStatus[] = ['ACTIVE', 'ARCHIVED']

export interface Site {
  id: number
  name: string
  description: string
  status: SiteStatus
  imageUrl: string
  addressId: number
}

export class SiteChangeRequest {
  constructor(
    public name: string,
    public description: string,
    public status: SiteStatus,
    public imageUrl: string,
    public address: AddressChangeRequest
  ) {}
}

export interface SiteGroup {
  group: Group
  visibleForAll: boolean
}
