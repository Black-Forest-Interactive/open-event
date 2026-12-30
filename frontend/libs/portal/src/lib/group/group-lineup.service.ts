import { Injectable } from '@angular/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'
import { GroupLineupInfo } from './group-appointment.api'

@Injectable({
  providedIn: 'root'
})
export class GroupLineupService extends BaseService {
  constructor() {
    super('portal/lineup')
    this.retryCount = 1
  }

  getLineups(): Observable<GroupLineupInfo[]> {
    return this.get('')
  }
}
