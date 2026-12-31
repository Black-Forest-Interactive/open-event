import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page } from '@open-event/shared'
import {
  Address,
  Group,
  PermissionSet,
  PermissionSetAccount,
  PermissionSetChangeRequest,
  Room,
  RoomChangeRequest,
  Site,
  SiteChangeRequest,
  SiteGroup,
  Venue,
  VenueAccess,
  VenueUsage,
  VenueChangeRequest,
  VenueLayout,
  VenueLayoutChangeRequest,
  VenueLayoutPlan
} from '@open-event/core'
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

  getSite(id: number): Observable<Site> {
    return this.get(`${id}`)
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

  getSiteGroups(id: number): Observable<SiteGroup[]> {
    return this.get(`${id}/group`)
  }

  assignSiteGroup(id: number, groupId: number, visibleForAll: boolean): Observable<SiteGroup[]> {
    return this.put(`${id}/group/${groupId}`, { value: visibleForAll })
  }

  revokeSiteGroup(id: number, groupId: number): Observable<SiteGroup[]> {
    return this.delete(`${id}/group/${groupId}`)
  }

  getRooms(id: number): Observable<Room[]> {
    return this.get(`${id}/room`)
  }

  createRoom(id: number, request: RoomChangeRequest): Observable<Room> {
    return this.post(`${id}/room`, request)
  }

  updateRoom(id: number, roomId: number, request: RoomChangeRequest): Observable<Room> {
    return this.put(`${id}/room/${roomId}`, request)
  }

  deleteRoom(id: number, roomId: number): Observable<Room> {
    return this.delete(`${id}/room/${roomId}`)
  }

  getRoomGroups(id: number, roomId: number): Observable<Group[]> {
    return this.get(`${id}/room/${roomId}/group`)
  }

  assignRoomGroup(id: number, roomId: number, groupId: number): Observable<Group[]> {
    return this.put(`${id}/room/${roomId}/group/${groupId}`, {})
  }

  revokeRoomGroup(id: number, roomId: number, groupId: number): Observable<Group[]> {
    return this.delete(`${id}/room/${roomId}/group/${groupId}`)
  }

  getVenues(id: number): Observable<Venue[]> {
    return this.get(`${id}/venue`)
  }

  updateVenue(id: number, roomId: number, request: VenueChangeRequest): Observable<Venue> {
    return this.put(`${id}/room/${roomId}/venue`, request)
  }

  getVenueUsage(id: number, roomId: number): Observable<VenueUsage> {
    return this.get(`${id}/room/${roomId}/venue/usage`)
  }

  deleteVenue(id: number, roomId: number): Observable<Venue> {
    return this.delete(`${id}/room/${roomId}/venue`)
  }

  getVenueGroups(id: number, roomId: number): Observable<VenueAccess> {
    return this.get(`${id}/room/${roomId}/venue/group`)
  }

  openVenue(id: number, roomId: number): Observable<VenueAccess> {
    return this.delete(`${id}/room/${roomId}/venue/group`)
  }

  assignVenueGroup(id: number, roomId: number, groupId: number): Observable<VenueAccess> {
    return this.put(`${id}/room/${roomId}/venue/group/${groupId}`, {})
  }

  revokeVenueGroup(id: number, roomId: number, groupId: number): Observable<VenueAccess> {
    return this.delete(`${id}/room/${roomId}/venue/group/${groupId}`)
  }

  getLayouts(id: number, roomId: number): Observable<VenueLayout[]> {
    return this.get(`${id}/room/${roomId}/venue/layout`)
  }

  getLayout(id: number, roomId: number, layoutId: number): Observable<VenueLayoutPlan> {
    return this.get(`${id}/room/${roomId}/venue/layout/${layoutId}`)
  }

  createLayout(id: number, roomId: number, request: VenueLayoutChangeRequest): Observable<VenueLayoutPlan> {
    return this.post(`${id}/room/${roomId}/venue/layout`, request)
  }

  updateLayout(id: number, roomId: number, layoutId: number, request: VenueLayoutChangeRequest): Observable<VenueLayoutPlan> {
    return this.put(`${id}/room/${roomId}/venue/layout/${layoutId}`, request)
  }

  setDefaultLayout(id: number, roomId: number, layoutId: number): Observable<VenueLayout> {
    return this.put(`${id}/room/${roomId}/venue/layout/${layoutId}/default`, {})
  }

  copyLayout(id: number, roomId: number, layoutId: number, name: string): Observable<VenueLayoutPlan> {
    return this.post(`${id}/room/${roomId}/venue/layout/${layoutId}/copy`, { name })
  }

  getLayoutUsage(id: number, roomId: number, layoutId: number): Observable<VenueUsage> {
    return this.get(`${id}/room/${roomId}/venue/layout/${layoutId}/usage`)
  }

  deleteLayout(id: number, roomId: number, layoutId: number): Observable<VenueLayout> {
    return this.delete(`${id}/room/${roomId}/venue/layout/${layoutId}`)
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
