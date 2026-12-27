import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { ModuleInfo } from '@open-event/core'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class ModuleService extends BaseService {
  constructor() {
    super('backoffice/module')
    this.retryCount = 0
  }

  getModules(): Observable<ModuleInfo[]> {
    return this.getAll()
  }

  setEnabled(key: string, enabled: boolean): Observable<ModuleInfo> {
    return this.put(`${key}/enabled`, new PatchRequest(enabled))
  }
}
