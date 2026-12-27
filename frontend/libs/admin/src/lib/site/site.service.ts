import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page } from '@open-event/shared'
import { Address, Group, PermissionSet, PermissionSetAccount, PermissionSetChangeRequest, Site, SiteChangeRequest } from '@open-event/core'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class SiteService extends BaseService {
  constructor() {
    super('backoffice/site')
    this.retryCount = 0
  }

  getSites(page: number, size: number): Observable<Page<Site>> {
    return this.getPaged('', page, size, new HttpParams().set('sort', 'name'))
  }

  getSiteAddress(id: number): Observable<Address> {
    return this.get(`${id}/address`)
  }

  getRoles(): Observable<string[]> {
    return this.get('role')
  }

  createSite(request: SiteChangeRequest): Observable<Site> {
    return this.post('', request)
  }

  updateSite(id: number, request: SiteChangeRequest): Observable<Site> {
    return this.put(`${id}`, request)
  }

  deleteSite(id: number): Observable<Site> {
    return this.delete(`${id}`)
  }

  getPermissionSets(id: number): Observable<PermissionSet[]> {
    return this.get(`${id}/permission`)
  }

  createPermissionSet(id: number, request: PermissionSetChangeRequest): Observable<PermissionSet> {
    return this.post(`${id}/permission`, request)
  }

  updatePermissionSet(id: number, permissionSetId: number, request: PermissionSetChangeRequest): Observable<PermissionSet> {
    return this.put(`${id}/permission/${permissionSetId}`, request)
  }

  deletePermissionSet(id: number, permissionSetId: number): Observable<PermissionSet> {
    return this.delete(`${id}/permission/${permissionSetId}`)
  }

  getAccounts(id: number, permissionSetId: number): Observable<PermissionSetAccount[]> {
    return this.get(`${id}/permission/${permissionSetId}/account`)
  }

  assignAccount(id: number, permissionSetId: number, accountId: number): Observable<PermissionSetAccount[]> {
    return this.put(`${id}/permission/${permissionSetId}/account/${accountId}`, {})
  }

  revokeAccount(id: number, permissionSetId: number, accountId: number): Observable<PermissionSetAccount[]> {
    return this.delete(`${id}/permission/${permissionSetId}/account/${accountId}`)
  }

  getGroups(id: number, permissionSetId: number): Observable<Group[]> {
    return this.get(`${id}/permission/${permissionSetId}/group`)
  }

  assignGroup(id: number, permissionSetId: number, groupId: number): Observable<Group[]> {
    return this.put(`${id}/permission/${permissionSetId}/group/${groupId}`, {})
  }

  revokeGroup(id: number, permissionSetId: number, groupId: number): Observable<Group[]> {
    return this.delete(`${id}/permission/${permissionSetId}/group/${groupId}`)
  }
}
