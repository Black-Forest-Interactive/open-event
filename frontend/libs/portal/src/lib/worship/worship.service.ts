import { HttpParams, HttpResponse } from '@angular/common/http'
import { Injectable } from '@angular/core'
import { AccountInfo } from '@open-event/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'
import { ProgramItemChangeRequest, WorshipChangeRequest, WorshipEntryInfo, WorshipInfo, WorshipSettings, WorshipSiteInfo } from './worship.api'

@Injectable({
  providedIn: 'root'
})
export class WorshipService extends BaseService {
  constructor() {
    super('portal/service')
    this.retryCount = 1
  }

  getService(id: number): Observable<WorshipInfo> {
    return this.get(`${id}`)
  }

  getServices(from: string): Observable<WorshipEntryInfo[]> {
    return this.get('', new HttpParams().set('from', from))
  }

  getSites(): Observable<WorshipSiteInfo[]> {
    return this.get('site')
  }

  getAccounts(siteId: number): Observable<AccountInfo[]> {
    return this.get(`site/${siteId}/account`)
  }

  getSettings(siteId: number): Observable<WorshipSettings> {
    return this.get(`site/${siteId}/settings`)
  }

  updateSettings(siteId: number, request: WorshipSettings): Observable<WorshipSettings> {
    return this.put(`site/${siteId}/settings`, request)
  }

  createService(siteId: number, request: WorshipChangeRequest): Observable<WorshipInfo> {
    return this.post(`site/${siteId}`, request)
  }

  updateService(id: number, request: WorshipChangeRequest): Observable<WorshipInfo> {
    return this.put(`${id}`, request)
  }

  cancelService(id: number): Observable<WorshipInfo> {
    return this.delete(`${id}`)
  }

  sendMail(id: number): Observable<WorshipInfo> {
    return this.post(`${id}/mail`, {})
  }

  getExcel(id: number): Observable<HttpResponse<Blob>> {
    return this.getBlob(`${id}/excel`)
  }

  getPdf(id: number): Observable<HttpResponse<Blob>> {
    return this.getBlob(`${id}/pdf`)
  }

  addItem(id: number, request: ProgramItemChangeRequest): Observable<WorshipInfo> {
    return this.post(`${id}/item`, request)
  }

  sortItems(id: number, itemIds: number[]): Observable<WorshipInfo> {
    return this.put(`${id}/item`, itemIds)
  }

  updateItem(id: number, itemId: number, request: ProgramItemChangeRequest): Observable<WorshipInfo> {
    return this.put(`${id}/item/${itemId}`, request)
  }

  removeItem(id: number, itemId: number): Observable<WorshipInfo> {
    return this.delete(`${id}/item/${itemId}`)
  }
}
