import { Injectable } from '@angular/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'

export interface VisitInfo {
  site: string
}

@Injectable({
  providedIn: 'root'
})
export class VisitService extends BaseService {
  constructor() {
    super('portal/visit')
    this.retryCount = 0
  }

  visit(token: string): Observable<VisitInfo> {
    return this.put(token, {})
  }
}
