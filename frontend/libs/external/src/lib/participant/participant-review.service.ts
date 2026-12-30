import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { PublicParticipantReview } from './participant-review.api'

@Injectable({
  providedIn: 'root'
})
export class ParticipantReviewService extends BaseService {
  constructor() {
    super('external/participant')
    this.retryCount = 0
  }

  getReview(token: string): Observable<PublicParticipantReview> {
    return this.get(token)
  }

  setTrust(token: string, value: 'ACCEPTED' | 'KNOWN'): Observable<PublicParticipantReview> {
    return this.put(token + '/trust', new PatchRequest(value))
  }

  reject(token: string): Observable<PublicParticipantReview> {
    return this.put(token + '/reject', {})
  }
}
