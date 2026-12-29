import { Injectable } from '@angular/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'
import { AppointmentAnswerRequest, GroupAppointmentAnswerInfo, GroupAppointmentChangeRequest, GroupAppointmentInfo } from './group-appointment.api'

@Injectable({
  providedIn: 'root'
})
export class GroupAppointmentService extends BaseService {
  constructor() {
    super('portal/group')
    this.retryCount = 1
  }

  getAppointments(groupId: number): Observable<GroupAppointmentInfo[]> {
    return this.get(`${groupId}/appointment`)
  }

  createAppointment(groupId: number, request: GroupAppointmentChangeRequest): Observable<GroupAppointmentInfo> {
    return this.post(`${groupId}/appointment`, request)
  }

  updateAppointment(groupId: number, id: number, request: GroupAppointmentChangeRequest): Observable<GroupAppointmentInfo> {
    return this.put(`${groupId}/appointment/${id}`, request)
  }

  cancelAppointment(groupId: number, id: number): Observable<GroupAppointmentInfo> {
    return this.delete(`${groupId}/appointment/${id}`)
  }

  askOpen(groupId: number, id: number): Observable<GroupAppointmentInfo> {
    return this.post(`${groupId}/appointment/${id}/reminder`, {})
  }

  getAnswers(groupId: number, id: number): Observable<GroupAppointmentAnswerInfo[]> {
    return this.get(`${groupId}/appointment/${id}/answer`)
  }

  answer(groupId: number, id: number, request: AppointmentAnswerRequest): Observable<GroupAppointmentInfo> {
    return this.put(`${groupId}/appointment/${id}/answer`, request)
  }
}
