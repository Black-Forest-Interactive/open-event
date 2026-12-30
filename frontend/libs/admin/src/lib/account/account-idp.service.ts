import { Injectable } from '@angular/core'
import { BaseService, PatchRequest } from '@open-event/shared'
import { Observable } from 'rxjs'
import { AccountIdpChangeRequest, AccountIdpInfo } from './account-idp.api'

@Injectable({
  providedIn: 'root'
})
export class AccountIdpService extends BaseService {
  constructor() {
    super('backoffice/account')
    this.retryCount = 0
  }

  getInfo(id: number): Observable<AccountIdpInfo> {
    return this.get(`${id}/idp`)
  }

  update(id: number, request: AccountIdpChangeRequest): Observable<AccountIdpInfo> {
    return this.put(`${id}/idp`, request)
  }

  setGroups(id: number, groupIds: string[]): Observable<AccountIdpInfo> {
    return this.put(`${id}/idp/group`, new PatchRequest(groupIds))
  }

  syncEnabled(id: number): Observable<AccountIdpInfo> {
    return this.put(`${id}/idp/enabled`, {})
  }

  sendVerification(id: number): Observable<boolean> {
    return this.post(`${id}/idp/verification`, {})
  }

  sendPasswordReset(id: number): Observable<boolean> {
    return this.post(`${id}/idp/password`, {})
  }

  logout(id: number): Observable<boolean> {
    return this.post(`${id}/idp/logout`, {})
  }
}
