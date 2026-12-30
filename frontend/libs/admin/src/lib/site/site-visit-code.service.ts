import { HttpResponse } from '@angular/common/http'
import { Injectable } from '@angular/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'

export interface SiteVisitCode {
  url: string
  created: string
}

@Injectable({
  providedIn: 'root'
})
export class SiteVisitCodeService extends BaseService {
  constructor() {
    super('backoffice/site')
    this.retryCount = 0
  }

  getCode(siteId: number): Observable<SiteVisitCode> {
    return this.get(`${siteId}/visit-code`)
  }

  createCode(siteId: number): Observable<SiteVisitCode> {
    return this.post(`${siteId}/visit-code`, {})
  }

  deleteCode(siteId: number): Observable<unknown> {
    return this.delete(`${siteId}/visit-code`)
  }

  getPdf(siteId: number): Observable<HttpResponse<Blob>> {
    return this.getBlob(`${siteId}/visit-code/pdf`)
  }
}
