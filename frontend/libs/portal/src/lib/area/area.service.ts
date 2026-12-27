import { Injectable } from '@angular/core'
import { BaseService, Page } from '@open-event/shared'
import { Observable } from 'rxjs'
import { Area } from '@open-event/core'

@Injectable({
  providedIn: 'root'
})
export class AreaService extends BaseService {
  constructor() {
    super('portal/group/area')
    this.retryCount = 1
  }

  getAreas(page: number, size: number): Observable<Page<Area>> {
    return this.getPaged('', page, size)
  }
}
