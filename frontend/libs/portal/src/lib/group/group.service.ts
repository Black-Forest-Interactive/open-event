import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page, PatchRequest } from '@open-event/shared'
import {
  Channel,
  ChannelChangeRequest,
  Group,
  GroupChangeRequest,
  Reference,
  ReferenceChangeRequest,
  Member,
  MemberJoinRequest,
  MemberRole,
  MemberSharingRequest,
  Schedule,
  ScheduleChangeRequest
} from '@open-event/core'
import { Observable } from 'rxjs'
import { AnnouncementChangeRequest } from '../announcement/announcement.service'
import {
  GroupAnnouncementInfo,
  GroupEventHost,
  GroupEventHostInfo,
  GroupEventInfo,
  GroupInfo,
  GroupInvitationInfo,
  GroupInvitationLink,
  GroupMailOption,
  GroupMailRequest,
  GroupMailResult,
  GroupMemberInfo,
  GroupReferenceInfo,
  GroupSearchRequest,
  GroupSearchResponse,
  GroupSiteOption,
  MemberAddRequest
} from './group.api'

@Injectable({
  providedIn: 'root'
})
export class GroupService extends BaseService {
  constructor() {
    super('portal/group')
    this.retryCount = 1
  }

  search(request: GroupSearchRequest, page: number, size: number): Observable<GroupSearchResponse> {
    const params = new HttpParams().set('page', page).set('size', size)
    return this.post('search', request, params)
  }

  getOwnGroups(): Observable<GroupInfo[]> {
    return this.get('own')
  }

  getGroup(id: number): Observable<GroupInfo> {
    return this.get(`${id}`)
  }

  createGroup(request: GroupChangeRequest): Observable<Group> {
    return this.post('', request)
  }

  getSites(): Observable<GroupSiteOption[]> {
    return this.get('site')
  }

  createGroupInSite(siteId: number, request: GroupChangeRequest): Observable<Group> {
    return this.post(`site/${siteId}`, request)
  }

  setSite(id: number, siteId: number, visibleForAll: boolean): Observable<GroupInfo> {
    return this.put(`${id}/site`, { siteId, visibleForAll })
  }

  removeSite(id: number): Observable<GroupInfo> {
    return this.delete(`${id}/site`)
  }

  updateGroup(id: number, request: GroupChangeRequest): Observable<Group> {
    return this.put(`${id}`, request)
  }

  deleteGroup(id: number): Observable<Group> {
    return this.delete(`${id}`)
  }

  getInvitation(id: number): Observable<GroupInvitationLink> {
    return this.get(`${id}/invitation`)
  }

  createInvitation(id: number): Observable<GroupInvitationLink> {
    return this.post(`${id}/invitation`, {})
  }

  revokeInvitation(id: number): Observable<void> {
    return this.delete(`${id}/invitation`)
  }

  findInvitation(token: string): Observable<GroupInvitationInfo> {
    return this.get(`invitation/${encodeURIComponent(token)}`)
  }

  acceptInvitation(token: string): Observable<Member> {
    return this.post(`invitation/${encodeURIComponent(token)}`, {})
  }

  getMembers(id: number): Observable<GroupMemberInfo[]> {
    return this.get(`${id}/member`)
  }

  getMailOptions(id: number, appointmentId?: number): Observable<GroupMailOption[]> {
    const params = appointmentId ? new HttpParams().set('appointmentId', appointmentId) : undefined
    return this.get(`${id}/mail`, params)
  }

  sendMail(id: number, request: GroupMailRequest): Observable<GroupMailResult> {
    return this.post(`${id}/mail`, request)
  }

  join(id: number, request: MemberJoinRequest): Observable<Member> {
    return this.post(`${id}/member`, request)
  }

  leave(id: number): Observable<Member> {
    return this.delete(`${id}/member`)
  }

  updateSharing(id: number, request: MemberSharingRequest): Observable<Member> {
    return this.put(`${id}/member/sharing`, request)
  }

  setMeetingPlace(id: number, addressId: number): Observable<Member> {
    return this.put(`${id}/member/address`, new PatchRequest(addressId))
  }

  clearMeetingPlace(id: number): Observable<Member> {
    return this.delete(`${id}/member/address`)
  }

  addMember(id: number, request: MemberAddRequest): Observable<Member> {
    return this.post(`${id}/member/account`, request)
  }

  removeMember(id: number, memberId: number): Observable<Member> {
    return this.delete(`${id}/member/${memberId}`)
  }

  confirmMember(id: number, memberId: number): Observable<Member> {
    return this.put(`${id}/member/${memberId}/confirm`, {})
  }

  rejectMember(id: number, memberId: number): Observable<Member> {
    return this.put(`${id}/member/${memberId}/reject`, {})
  }

  setMemberRole(id: number, memberId: number, role: MemberRole): Observable<Member> {
    return this.put(`${id}/member/${memberId}/role`, new PatchRequest(role))
  }

  setMemberResponsibilities(id: number, memberId: number, responsibilityIds: number[]): Observable<Member> {
    return this.put(`${id}/member/${memberId}/responsibility`, new PatchRequest(responsibilityIds))
  }

  addSchedule(id: number, request: ScheduleChangeRequest): Observable<Schedule> {
    return this.post(`${id}/schedule`, request)
  }

  updateSchedule(id: number, scheduleId: number, request: ScheduleChangeRequest): Observable<Schedule> {
    return this.put(`${id}/schedule/${scheduleId}`, request)
  }

  removeSchedule(id: number, scheduleId: number): Observable<Schedule> {
    return this.delete(`${id}/schedule/${scheduleId}`)
  }

  getChannels(id: number): Observable<Channel[]> {
    return this.get(`${id}/channel`)
  }

  addChannel(id: number, request: ChannelChangeRequest): Observable<Channel> {
    return this.post(`${id}/channel`, request)
  }

  updateChannel(id: number, channelId: number, request: ChannelChangeRequest): Observable<Channel> {
    return this.put(`${id}/channel/${channelId}`, request)
  }

  removeChannel(id: number, channelId: number): Observable<Channel> {
    return this.delete(`${id}/channel/${channelId}`)
  }

  getReferences(id: number): Observable<GroupReferenceInfo[]> {
    return this.get(`${id}/reference`)
  }

  addReference(id: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.post(`${id}/reference`, request)
  }

  updateReference(id: number, referenceId: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.put(`${id}/reference/${referenceId}`, request)
  }

  sortReferences(id: number, referenceIds: number[]): Observable<GroupReferenceInfo[]> {
    return this.put(`${id}/reference`, referenceIds)
  }

  setReferencePublished(id: number, referenceId: number, published: boolean): Observable<GroupReferenceInfo> {
    return this.put(`${id}/reference/${referenceId}/published`, new PatchRequest(published))
  }

  getEventHostOptions(): Observable<GroupEventHost[]> {
    return this.get('event/host')
  }

  getEventHost(eventId: number): Observable<GroupEventHostInfo> {
    return this.get(`event/${eventId}/host`)
  }

  setEventHost(eventId: number, groupId: number): Observable<GroupEventHostInfo> {
    return this.put(`event/${eventId}/host`, new PatchRequest(groupId))
  }

  clearEventHost(eventId: number): Observable<GroupEventHostInfo> {
    return this.delete(`event/${eventId}/host`)
  }

  removeReference(id: number, referenceId: number): Observable<Reference> {
    return this.delete(`${id}/reference/${referenceId}`)
  }

  getEvents(id: number, page: number, size: number): Observable<Page<GroupEventInfo>> {
    return this.getPaged(`${id}/event`, page, size)
  }

  getAnnouncements(id: number, page: number, size: number): Observable<Page<GroupAnnouncementInfo>> {
    return this.getPaged(`${id}/announcement`, page, size)
  }

  addAnnouncement(id: number, request: AnnouncementChangeRequest): Observable<GroupAnnouncementInfo> {
    return this.post(`${id}/announcement`, request)
  }

  removeAnnouncement(id: number, announcementId: number): Observable<GroupAnnouncementInfo> {
    return this.delete(`${id}/announcement/${announcementId}`)
  }
}
