import { HttpParams } from '@angular/common/http'
import { Injectable } from '@angular/core'
import { Reference, ReferenceChangeRequest } from '@open-event/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'
import { SongChangeRequest, SongInfo, SongSiteInfo, SongUsageInfo } from './song.api'

@Injectable({
  providedIn: 'root'
})
export class SongService extends BaseService {
  constructor() {
    super('portal/song')
    this.retryCount = 1
  }

  getSongs(): Observable<SongInfo[]> {
    return this.get('')
  }

  getSites(): Observable<SongSiteInfo[]> {
    return this.get('site')
  }

  getUsage(from: string): Observable<SongUsageInfo[]> {
    return this.get('usage', new HttpParams().set('from', from))
  }

  getSong(id: number): Observable<SongInfo> {
    return this.get(`${id}`)
  }

  createSong(siteId: number, request: SongChangeRequest): Observable<SongInfo> {
    return this.post(`site/${siteId}`, request)
  }

  updateSong(id: number, request: SongChangeRequest): Observable<SongInfo> {
    return this.put(`${id}`, request)
  }

  deleteSong(id: number): Observable<unknown> {
    return this.delete(`${id}`)
  }

  addReference(id: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.post(`${id}/reference`, request)
  }

  sortReferences(id: number, referenceIds: number[]): Observable<Reference[]> {
    return this.put(`${id}/reference`, referenceIds)
  }

  updateReference(id: number, referenceId: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.put(`${id}/reference/${referenceId}`, request)
  }

  removeReference(id: number, referenceId: number): Observable<Reference> {
    return this.delete(`${id}/reference/${referenceId}`)
  }

  addFolder(siteId: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.post(`site/${siteId}/folder`, request)
  }

  sortFolders(siteId: number, referenceIds: number[]): Observable<Reference[]> {
    return this.put(`site/${siteId}/folder`, referenceIds)
  }

  updateFolder(siteId: number, referenceId: number, request: ReferenceChangeRequest): Observable<Reference> {
    return this.put(`site/${siteId}/folder/${referenceId}`, request)
  }

  removeFolder(siteId: number, referenceId: number): Observable<Reference> {
    return this.delete(`site/${siteId}/folder/${referenceId}`)
  }
}
