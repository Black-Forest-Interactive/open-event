import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page } from '@open-event/shared'
import { Responsibility, ResponsibilityChangeRequest } from '@open-event/core'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class ResponsibilityService extends BaseService {
  constructor() {
    super('backoffice/group/responsibility')
    this.retryCount = 0
  }

  getResponsibilities(page: number, size: number): Observable<Page<Responsibility>> {
    return this.getPaged('', page, size, new HttpParams().set('sort', 'name'))
  }

  createResponsibility(request: ResponsibilityChangeRequest): Observable<Responsibility> {
    return this.post('', request)
  }

  updateResponsibility(id: number, request: ResponsibilityChangeRequest): Observable<Responsibility> {
    return this.put(`${id}`, request)
  }

  deleteResponsibility(id: number): Observable<Responsibility> {
    return this.delete(`${id}`)
  }
}
