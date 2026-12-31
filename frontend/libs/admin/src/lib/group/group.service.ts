import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page, PatchRequest } from '@open-event/shared'
import { AccountInfo, Group, GroupChangeRequest, Member, MemberRole, MemberStatus } from '@open-event/core'
import { Observable } from 'rxjs'

export type GroupSearchEntry = Pick<Group, 'id' | 'title' | 'type' | 'status'> & { siteId?: number | null }

export interface GroupDetailInfo {
  group: Group
  categoryIds: number[]
  audienceIds: number[]
  properties: Record<number, string>
  site: string | null
  canManageMembers: boolean
}

export interface GroupMemberEntry {
  id: number
  account: AccountInfo
  role: MemberRole
  status: MemberStatus
  withoutLogin: boolean
  lastLeader: boolean
}

@Injectable({
  providedIn: 'root'
})
export class GroupService extends BaseService {
  constructor() {
    super('backoffice/group')
    this.retryCount = 0
  }

  search(fullTextSearch: string, page: number, size: number): Observable<{ result: Page<GroupSearchEntry> }> {
    return this.post('search', { fullTextSearch }, new HttpParams().set('page', page).set('size', size))
  }

  getInfo(id: number): Observable<GroupDetailInfo> {
    return this.get(`${id}/info`)
  }

  createGroup(request: GroupChangeRequest): Observable<Group> {
    return this.post('', request)
  }

  updateGroup(id: number, request: GroupChangeRequest): Observable<Group> {
    return this.put(`${id}`, request)
  }

  deleteGroup(id: number): Observable<Group> {
    return this.delete(`${id}`)
  }

  getMembers(id: number): Observable<GroupMemberEntry[]> {
    return this.get(`${id}/member`)
  }

  addMember(id: number, accountId: number): Observable<Member> {
    return this.post(`${id}/member/${accountId}`, {})
  }

  setMemberRole(id: number, memberId: number, role: MemberRole): Observable<Member> {
    return this.put(`${id}/member/${memberId}/role`, new PatchRequest(role))
  }

  removeMember(id: number, memberId: number): Observable<Member> {
    return this.delete(`${id}/member/${memberId}`)
  }
}
