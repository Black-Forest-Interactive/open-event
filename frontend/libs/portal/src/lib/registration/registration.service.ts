import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { Participant, ParticipantAddRequest, ParticipantCancelRequest, ParticipantTrust, ParticipateRequest, ParticipateResponse, RegistrationDetails } from '@open-event/core'

@Injectable({
  providedIn: 'root'
})
export class RegistrationService extends BaseService {
  constructor() {
    super('portal/registration')
    this.retryCount = 1
  }

  getParticipants(id: number): Observable<Participant[]> {
    return this.get('' + id + '/participant')
  }

  addParticipant(id: number, request: ParticipateRequest): Observable<ParticipateResponse> {
    return this.post('' + id + '/participant', request)
  }

  changeParticipant(id: number, request: ParticipateRequest): Observable<ParticipateResponse> {
    return this.put('' + id + '/participant', request)
  }

  removeParticipant(id: number): Observable<ParticipateResponse> {
    return this.delete('' + id + '/participant')
  }

  cancelParticipant(id: number, request: ParticipantCancelRequest): Observable<ParticipateResponse> {
    return this.post(`${id}/participant/cancel`, request)
  }

  moderationParticipateManual(id: number, request: ParticipantAddRequest): Observable<ParticipateResponse> {
    return this.post('' + id + '/participant/manual', request)
  }

  moderationChangeParticipant(id: number, participantId: number, request: ParticipateRequest): Observable<ParticipateResponse> {
    return this.put(id + '/participant/' + participantId, request)
  }

  setTrust(id: number, participantId: number, value: ParticipantTrust): Observable<Participant> {
    return this.put(`${id}/participant/${participantId}/trust`, new PatchRequest(value))
  }

  moderationRemoveParticipant(id: number, participantId: number, request: ParticipantCancelRequest): Observable<ParticipateResponse> {
    return this.post(`${id}/participant/${participantId}/cancel`, request)
  }

  getDetails(id: number): Observable<RegistrationDetails> {
    return this.get(id + '/details')
  }
}
