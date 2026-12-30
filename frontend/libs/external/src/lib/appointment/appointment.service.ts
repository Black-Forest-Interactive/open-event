import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { PublicAppointment, PublicAppointmentAnswer } from './appointment.api'

@Injectable({
  providedIn: 'root'
})
export class AppointmentService extends BaseService {
  constructor() {
    super('external/appointment')
    this.retryCount = 0
  }

  getAppointment(token: string): Observable<PublicAppointment> {
    return this.get(token)
  }

  answer(token: string, answer: PublicAppointmentAnswer): Observable<PublicAppointment> {
    return this.put(token + '/answer', new PatchRequest(answer))
  }
}
