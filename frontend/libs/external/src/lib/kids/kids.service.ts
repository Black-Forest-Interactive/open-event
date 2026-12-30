import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { PublicAppointmentAnswer } from '../appointment/appointment.api'
import { PublicKidsPoll } from './kids.api'

@Injectable({
  providedIn: 'root'
})
export class KidsService extends BaseService {
  constructor() {
    super('external/kids')
    this.retryCount = 0
  }

  getPoll(token: string): Observable<PublicKidsPoll> {
    return this.get(token)
  }

  answer(token: string, appointmentId: number, answer: PublicAppointmentAnswer): Observable<PublicKidsPoll> {
    return this.put(`${token}/answer/${appointmentId}`, new PatchRequest(answer))
  }
}
