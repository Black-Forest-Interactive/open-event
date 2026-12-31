import {
  AccountInfo,
  Area,
  Audience,
  Category,
  Group,
  GroupAvailability,
  GroupProperty,
  GroupStatus,
  GroupType,
  Member,
  MemberRole,
  MemberStatus,
  PropertyType,
  Responsibility,
  Schedule,
  ScheduleOccurrence,
  Reference
} from '@open-event/core'
import { Page } from '@open-event/shared'

export interface GroupInfo {
  group: Group
  area: Area | undefined
  categories: Category[]
  audiences: Audience[]
  properties: GroupProperty[]
  schedules: Schedule[]
  next: ScheduleOccurrence[]
  leaders: AccountInfo[]
  memberCount: number
  availability: GroupAvailability
  freeSeats: number | null
  membership: Member | undefined
  hasChannels: boolean
  canEdit: boolean
  canDelete: boolean
  canJoin: boolean
  canLeave: boolean
  canWriteAnnouncements: boolean
  canMailMembers: boolean
  canAddMembers: boolean
  canChangeReferences: boolean
  canChangeChannels: boolean
  canManageMembers: boolean
  site: GroupSiteInfo | null
}

export interface GroupSiteInfo {
  id: number
  name: string
  visibleForAll: boolean
  canChange: boolean
}

export interface GroupSiteOption {
  id: number
  name: string
}

export interface GroupInvitationLink {
  token: string
  expires: string
}

export type GroupInvitationState = 'OPEN' | 'MEMBER' | 'FULL' | 'NO_ACCESS'

export interface GroupInvitationInfo {
  groupId: number
  type: GroupType
  title: string
  shortText: string
  site: string | null
  invitedBy: AccountInfo | null
  expires: string
  state: GroupInvitationState
}

export interface GroupMeetingPlace {
  street: string
  streetNumber: string
  zip: string
  city: string
  additionalInfo: string
}

export interface GroupMemberInfo {
  id: number
  account: AccountInfo
  role: MemberRole
  status: MemberStatus
  note: string
  phone: string
  mobile: string
  joined: string
  birthday: string | undefined
  meetingPlace: GroupMeetingPlace | undefined
  responsibilities: Responsibility[]
  canChangeRole: boolean
  canChangeResponsibilities: boolean
  canRemove: boolean
  withoutLogin: boolean
}

export interface MemberAddRequest {
  firstName: string
  lastName: string
  email: string
}

export type GroupMailTarget = 'ALL' | 'LEADERS' | 'INVITED' | 'ACCEPTED' | 'OPEN'

export interface GroupMailOption {
  target: GroupMailTarget
  amount: number
  appointmentId: number | null
  title: string | null
  start: string | null
}

export interface GroupMailRequest {
  target: GroupMailTarget
  appointmentId: number | null
  subject: string
  message: string
  copy: boolean
  attachments: GroupMailAttachment[]
}

export interface GroupMailAttachment {
  name: string
  data: string
}

export interface GroupMailResult {
  amount: number
}

export interface GroupAnnouncementInfo {
  id: number
  subject: string
  content: string
  author: AccountInfo
  timestamp: string
}

export interface GroupReferenceInfo extends Reference {
  published: boolean
}

export interface GroupEventHost {
  id: number
  title: string
  type: GroupType
  readable: boolean
}

export interface GroupEventHostInfo {
  host: GroupEventHost | null
}

export interface GroupEventInfo {
  id: number
  title: string
  shortText: string
  start: string
  finish: string
  owner: AccountInfo
}

export type DayOfWeek = 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY'
export type DayTime = 'MORNING' | 'AFTERNOON' | 'EVENING'

export const DAYS_OF_WEEK: DayOfWeek[] = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']
export const DAY_TIMES: DayTime[] = ['MORNING', 'AFTERNOON', 'EVENING']

export class GroupPropertyFilter {
  constructor(
    public propertyId: number,
    public value: string
  ) {}
}

export class GroupSearchRequest {
  constructor(
    public fullTextSearch: string,
    public types: GroupType[],
    public daysOfWeek: DayOfWeek[],
    public dayTimes: DayTime[],
    public audiences: string[],
    public properties: GroupPropertyFilter[],
    public ownGroups: boolean,
    public openOnly: boolean
  ) {}
}

export interface GroupSearchEntryProperty {
  id: number
  name: string
  type: PropertyType
  value: string
}

export interface GroupSearchEntry {
  id: string
  type: GroupType
  title: string
  shortText: string
  status: GroupStatus

  areaId: number
  areaName: string
  areaRadius: number
  lat: number
  lon: number

  schedules: Schedule[]
  next: ScheduleOccurrence | undefined
  properties: GroupSearchEntryProperty[]
  categories: string[]
  audiences: string[]

  leaders: AccountInfo[]
  memberAmount: number
  requestAmount: number
  availability: GroupAvailability
  freeSeats: number | null

  member: boolean
  requested: boolean
  canEdit: boolean
}

export interface GroupSearchResponse {
  result: Page<GroupSearchEntry>
}
