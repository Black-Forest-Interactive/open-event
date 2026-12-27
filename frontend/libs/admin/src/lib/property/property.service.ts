import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page } from '@open-event/shared'
import { Property, PropertyChangeRequest } from '@open-event/core'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class PropertyService extends BaseService {
  constructor() {
    super('backoffice/group/property')
    this.retryCount = 0
  }

  getProperties(page: number, size: number): Observable<Page<Property>> {
    return this.getPaged('', page, size, new HttpParams().set('sort', 'name'))
  }

  createProperty(request: PropertyChangeRequest): Observable<Property> {
    return this.post('', request)
  }

  updateProperty(id: number, request: PropertyChangeRequest): Observable<Property> {
    return this.put(`${id}`, request)
  }

  deleteProperty(id: number): Observable<Property> {
    return this.delete(`${id}`)
  }
}
