import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page } from '@open-event/shared'
import { Observable } from 'rxjs'
import { Responsibility } from '@open-event/core'

@Injectable({
  providedIn: 'root'
})
export class ResponsibilityService extends BaseService {
  constructor() {
    super('portal/group/responsibility')
    this.retryCount = 1
  }

  getResponsibilities(page: number, size: number): Observable<Page<Responsibility>> {
    return this.getPaged('', page, size, new HttpParams().set('sort', 'name'))
  }
}
