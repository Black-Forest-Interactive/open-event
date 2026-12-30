export interface AccountIdpGroup {
  id: string
  name: string
  path: string
  roles: string[]
  member: boolean
  editable: boolean
}

export interface AccountIdpUser {
  username: string
  firstName: string
  lastName: string
  email: string
  emailVerified: boolean
  enabled: boolean
  groups: AccountIdpGroup[]
  roles: string[]
}

export interface AccountIdpInfo {
  available: boolean
  own: boolean
  user: AccountIdpUser | null
}

export class AccountIdpChangeRequest {
  constructor(
    public firstName: string,
    public lastName: string,
    public email: string
  ) {}
}
