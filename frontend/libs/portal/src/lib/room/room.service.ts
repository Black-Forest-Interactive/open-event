import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { RoomBookingChangeRequest, RoomBookingInfo, RoomBookingOccurrence, RoomBookingSeriesChangeRequest, RoomInfo, RoomRequestInfo } from './room.api'

@Injectable({
  providedIn: 'root'
})
export class RoomService extends BaseService {
  constructor() {
    super('portal/room')
    this.retryCount = 1
  }

  getRooms(): Observable<RoomInfo[]> {
    return this.get('')
  }

  getRoom(id: number): Observable<RoomInfo> {
    return this.get(`${id}`)
  }

  getBookings(id: number, from: string, to: string): Observable<RoomBookingInfo[]> {
    return this.get(`${id}/booking`, new HttpParams().set('from', from).set('to', to))
  }

  getOwnBookings(): Observable<RoomBookingInfo[]> {
    return this.get('booking/own')
  }

  getRequests(): Observable<RoomRequestInfo[]> {
    return this.get('request')
  }

  createBooking(id: number, groupId: number, request: RoomBookingChangeRequest): Observable<RoomBookingInfo> {
    return this.post(`${id}/group/${groupId}/booking`, request)
  }

  confirmBooking(bookingId: number): Observable<RoomBookingInfo> {
    return this.put(`booking/${bookingId}/confirm`, {})
  }

  rejectBooking(bookingId: number, reason: string): Observable<RoomBookingInfo> {
    return this.put(`booking/${bookingId}/reject`, new PatchRequest(reason))
  }

  cancelBooking(bookingId: number): Observable<RoomBookingInfo> {
    return this.delete(`booking/${bookingId}`)
  }

  previewSeries(id: number, request: RoomBookingSeriesChangeRequest): Observable<RoomBookingOccurrence[]> {
    return this.post(`${id}/series/preview`, request)
  }

  createSeries(id: number, groupId: number, request: RoomBookingSeriesChangeRequest): Observable<RoomBookingInfo[]> {
    return this.post(`${id}/group/${groupId}/series`, request)
  }

  confirmSeries(seriesId: number): Observable<RoomBookingInfo[]> {
    return this.put(`series/${seriesId}/confirm`, {})
  }

  rejectSeries(seriesId: number, reason: string): Observable<RoomBookingInfo[]> {
    return this.put(`series/${seriesId}/reject`, new PatchRequest(reason))
  }

  cancelSeries(seriesId: number): Observable<RoomBookingInfo[]> {
    return this.delete(`series/${seriesId}`)
  }
}
