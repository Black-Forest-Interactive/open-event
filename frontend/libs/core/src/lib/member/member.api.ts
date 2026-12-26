export type MemberRole = 'LEADER' | 'HOST' | 'MEMBER'
export type MemberStatus = 'REQUESTED' | 'ACTIVE' | 'INACTIVE'

export const MEMBER_ROLES: MemberRole[] = ['MEMBER', 'HOST', 'LEADER']

export interface Member {
  id: number
  accountId: number
  groupId: number
  role: MemberRole
  status: MemberStatus
  note: string
  sharePhone: boolean
  shareEmail: boolean
  shareBirthday: boolean
  addressId: number | undefined
  created: string
}

export class MemberJoinRequest {
  constructor(
    public note: string,
    public sharePhone: boolean,
    public shareEmail: boolean,
    public shareBirthday: boolean
  ) {}
}

export class MemberSharingRequest {
  constructor(
    public sharePhone: boolean,
    public shareEmail: boolean,
    public shareBirthday: boolean
  ) {}
}
