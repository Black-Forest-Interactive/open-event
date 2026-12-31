import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { NoticeAccessInfo, NoticeChangeRequest, NoticeInfo } from './notice.api'

@Injectable({
  providedIn: 'root'
})
export class NoticeService extends BaseService {
  constructor() {
    super('portal/notice')
    this.retryCount = 1
  }

  getNotices(): Observable<NoticeInfo[]> {
    return this.get('')
  }

  getOwnNotices(): Observable<NoticeInfo[]> {
    return this.get('own')
  }

  getAccess(): Observable<NoticeAccessInfo> {
    return this.get('access')
  }

  getRequests(): Observable<NoticeInfo[]> {
    return this.get('request')
  }

  getNotice(id: number): Observable<NoticeInfo> {
    return this.get(`${id}`)
  }

  createNotice(request: NoticeChangeRequest): Observable<NoticeInfo> {
    return this.post('', request)
  }

  updateNotice(id: number, request: NoticeChangeRequest): Observable<NoticeInfo> {
    return this.put(`${id}`, request)
  }

  deleteNotice(id: number): Observable<NoticeInfo> {
    return this.delete(`${id}`)
  }

  setDone(id: number, done: boolean): Observable<NoticeInfo> {
    return this.put(`${id}/done`, new PatchRequest(done))
  }

  confirm(id: number): Observable<NoticeInfo> {
    return this.put(`${id}/confirm`, {})
  }

  reject(id: number, reason: string): Observable<NoticeInfo> {
    return this.put(`${id}/reject`, new PatchRequest(reason))
  }

  sendMessage(id: number, message: string): Observable<NoticeInfo> {
    return this.post(`${id}/message`, new PatchRequest(message))
  }

  report(id: number, reason: string): Observable<NoticeInfo> {
    return this.post(`${id}/report`, new PatchRequest(reason))
  }

  dismissReports(id: number): Observable<NoticeInfo> {
    return this.delete(`${id}/report`)
  }
}
