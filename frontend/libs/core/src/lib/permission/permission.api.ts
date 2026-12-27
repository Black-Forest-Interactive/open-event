import { AccountInfo } from '../account'
import { Group } from '../group'

export interface PermissionSet {
  id: number
  name: string
  description: string
  roles: string[]
}

export class PermissionSetChangeRequest {
  constructor(
    public name: string,
    public description: string,
    public roles: string[]
  ) {}
}

export interface PermissionSetAccount {
  account: AccountInfo
  groups: Group[]
}
