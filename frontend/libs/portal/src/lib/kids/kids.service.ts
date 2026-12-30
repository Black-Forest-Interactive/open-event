import { HttpParams } from '@angular/common/http'
import { Injectable } from '@angular/core'
import { Reference, ReferenceChangeRequest } from '@open-event/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import {
  KidsAssignmentChangeRequest,
  KidsDayChangeRequest,
  KidsDayInfo,
  KidsDayPlanRequest,
  KidsGroupChangeRequest,
  KidsGroupInfo,
  KidsMusicInfo,
  KidsMusicSettings,
  KidsMusicSiteInfo,
  KidsPollAnswerInfo,
  KidsPollInfo,
  KidsPollRequest,
  KidsServiceChangeRequest,
  KidsServiceInfo,
  KidsStaffingInfo
} from './kids.api'

@Injectable({
  providedIn: 'root'
})
export class KidsService extends BaseService {
  constructor() {
    super('portal/kids')
    this.retryCount = 1
  }

  getGroups(): Observable<KidsGroupInfo[]> {
    return this.get('')
  }

  getStaffing(): Observable<KidsStaffingInfo[]> {
    return this.get('staffing')
  }

  getGroup(id: number): Observable<KidsGroupInfo> {
    return this.get(`${id}`)
  }

  updateGroup(id: number, request: KidsGroupChangeRequest): Observable<KidsGroupInfo> {
    return this.put(`${id}`, request)
  }

  getDays(id: number, from: string): Observable<KidsDayInfo[]> {
    return this.get(`${id}/day`, new HttpParams().set('from', from))
  }

  planDays(id: number, request: KidsDayPlanRequest): Observable<KidsDayInfo[]> {
    return this.post(`${id}/day`, request)
  }

  getDay(id: number, dayId: number): Observable<KidsDayInfo> {
    return this.get(`${id}/day/${dayId}`)
  }

  updateDay(id: number, dayId: number, request: KidsDayChangeRequest): Observable<KidsDayInfo> {
    return this.put(`${id}/day/${dayId}`, request)
  }

  setCanceled(id: number, dayId: number, canceled: boolean): Observable<KidsDayInfo> {
    return this.put(`${id}/day/${dayId}/canceled`, new PatchRequest(canceled))
  }

  deleteDay(id: number, dayId: number): Observable<KidsDayInfo> {
    return this.delete(`${id}/day/${dayId}`)
  }

  addService(id: number, dayId: number, request: KidsServiceChangeRequest): Observable<KidsServiceInfo> {
    return this.post(`${id}/day/${dayId}/service`, request)
  }

  updateService(id: number, dayId: number, appointmentId: number, request: KidsServiceChangeRequest): Observable<KidsServiceInfo> {
    return this.put(`${id}/day/${dayId}/service/${appointmentId}`, request)
  }

  cancelService(id: number, dayId: number, appointmentId: number): Observable<KidsServiceInfo> {
    return this.delete(`${id}/day/${dayId}/service/${appointmentId}`)
  }

  setChildren(id: number, dayId: number, appointmentId: number, children: number | null): Observable<KidsServiceInfo> {
    return this.put(`${id}/day/${dayId}/service/${appointmentId}/children`, new PatchRequest(children))
  }

  getCandidates(id: number, dayId: number, appointmentId: number): Observable<KidsPollAnswerInfo[]> {
    return this.get(`${id}/day/${dayId}/service/${appointmentId}/candidate`)
  }

  addAssignment(id: number, dayId: number, appointmentId: number, request: KidsAssignmentChangeRequest): Observable<KidsServiceInfo> {
    return this.post(`${id}/day/${dayId}/service/${appointmentId}/assignment`, request)
  }

  removeAssignment(id: number, dayId: number, appointmentId: number, assignmentId: number): Observable<KidsServiceInfo> {
    return this.delete(`${id}/day/${dayId}/service/${appointmentId}/assignment/${assignmentId}`)
  }

  notifyAssigned(id: number): Observable<KidsPollInfo> {
    return this.post(`${id}/assignment/notification`, {})
  }

  getPoll(id: number): Observable<KidsPollInfo> {
    return this.get(`${id}/poll`)
  }

  startPoll(id: number, request: KidsPollRequest): Observable<KidsPollInfo> {
    return this.post(`${id}/poll`, request)
  }

  askOpen(id: number): Observable<KidsPollInfo> {
    return this.post(`${id}/poll/reminder`, {})
  }

  addReference(id: number, dayId: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.post(`${id}/day/${dayId}/reference`, request)
  }

  sortReferences(id: number, dayId: number, referenceIds: number[]): Observable<Reference[]> {
    return this.put(`${id}/day/${dayId}/reference`, referenceIds)
  }

  updateReference(id: number, dayId: number, referenceId: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.put(`${id}/day/${dayId}/reference/${referenceId}`, request)
  }

  removeReference(id: number, dayId: number, referenceId: number): Observable<Reference> {
    return this.delete(`${id}/day/${dayId}/reference/${referenceId}`)
  }

  getMusicSites(): Observable<KidsMusicSiteInfo[]> {
    return this.get('music')
  }

  getMusic(siteId: number): Observable<KidsMusicInfo> {
    return this.get(`music/${siteId}`)
  }

  updateMusicSettings(siteId: number, request: KidsMusicSettings): Observable<KidsMusicInfo> {
    return this.put(`music/${siteId}/settings`, request)
  }

  setMusicSongs(siteId: number, date: string, songIds: number[]): Observable<KidsMusicInfo> {
    return this.put(`music/${siteId}/day/${date}`, songIds)
  }

  sendMusicMail(siteId: number, date: string): Observable<{ amount: number }> {
    return this.post(`music/${siteId}/day/${date}/mail`, {})
  }
}
