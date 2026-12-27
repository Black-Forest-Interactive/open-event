import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { PublicRoomRequest } from './room.api'

@Injectable({
  providedIn: 'root'
})
export class RoomService extends BaseService {
  constructor() {
    super('external/room')
    this.retryCount = 0
  }

  getRequest(token: string): Observable<PublicRoomRequest> {
    return this.get(token)
  }

  confirm(token: string): Observable<PublicRoomRequest> {
    return this.put(token + '/confirm', {})
  }

  reject(token: string, reason: string): Observable<PublicRoomRequest> {
    return this.put(token + '/reject', new PatchRequest(reason))
  }
}
