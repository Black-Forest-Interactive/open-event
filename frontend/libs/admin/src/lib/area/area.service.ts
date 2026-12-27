import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page } from '@open-event/shared'
import { Area, AreaChangeRequest } from '@open-event/core'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class AreaService extends BaseService {
  constructor() {
    super('backoffice/group/area')
    this.retryCount = 0
  }

  getAreas(page: number, size: number): Observable<Page<Area>> {
    return this.getPaged('', page, size, new HttpParams().set('sort', 'name'))
  }

  createArea(request: AreaChangeRequest): Observable<Area> {
    return this.post('', request)
  }

  updateArea(id: number, request: AreaChangeRequest): Observable<Area> {
    return this.put(`${id}`, request)
  }

  deleteArea(id: number): Observable<Area> {
    return this.delete(`${id}`)
  }
}
