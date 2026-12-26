import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page, PatchRequest } from '@open-event/shared'
import { Channel, ChannelChangeRequest, Group, GroupChangeRequest, Reference, ReferenceChangeRequest, Member, MemberJoinRequest, MemberRole, MemberSharingRequest, Schedule, ScheduleChangeRequest } from '@open-event/core'
import { Observable } from 'rxjs'
import { AnnouncementChangeRequest } from '../announcement/announcement.service'
import { GroupAnnouncementInfo, GroupEventInfo, GroupInfo, GroupMailInfo, GroupMemberInfo, GroupSearchRequest, GroupSearchResponse } from './group.api'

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

  getGroup(id: number): Observable<GroupInfo> {
    return this.get(`${id}`)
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

  getMembers(id: number): Observable<GroupMemberInfo[]> {
    return this.get(`${id}/member`)
  }

  getMailInfo(id: number): Observable<GroupMailInfo> {
    return this.get(`${id}/member/mail`)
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

  getReferences(id: number): Observable<Reference[]> {
    return this.get(`${id}/reference`)
  }

  addReference(id: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.post(`${id}/reference`, request)
  }

  updateReference(id: number, referenceId: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.put(`${id}/reference/${referenceId}`, request)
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
