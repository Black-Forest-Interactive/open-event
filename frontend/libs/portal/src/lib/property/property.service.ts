import { Injectable } from '@angular/core'
import { BaseService, Page } from '@open-event/shared'
import { Observable } from 'rxjs'
import { Property } from '@open-event/core'

@Injectable({
  providedIn: 'root'
})
export class PropertyService extends BaseService {
  constructor() {
    super('portal/group/property')
    this.retryCount = 1
  }

  getProperties(page: number, size: number): Observable<Page<Property>> {
    return this.getPaged('', page, size)
  }
}
