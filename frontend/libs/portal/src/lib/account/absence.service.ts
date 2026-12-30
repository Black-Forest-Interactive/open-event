import { Injectable } from '@angular/core'
import { BaseService } from '@open-event/shared'
import { Observable } from 'rxjs'
import { Absence, AbsenceChangeRequest } from './absence.api'

@Injectable({
  providedIn: 'root'
})
export class AbsenceService extends BaseService {
  constructor() {
    super('portal/account/absence')
    this.retryCount = 1
  }

  getUpcoming(): Observable<Absence[]> {
    return this.get('')
  }

  createAbsence(request: AbsenceChangeRequest): Observable<Absence> {
    return this.post('', request)
  }

  deleteAbsence(id: number): Observable<Absence> {
    return this.delete(`${id}`)
  }
}
