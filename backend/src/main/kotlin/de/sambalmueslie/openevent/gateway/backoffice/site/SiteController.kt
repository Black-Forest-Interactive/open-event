package de.sambalmueslie.openevent.gateway.backoffice.site

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.site.api.SiteChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import io.micronaut.data.model.Pageable
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/site")
@Tag(name = "BACKOFFICE Site API")
class SiteController(private val service: SiteGuardService) {

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Get()
    fun getAll(auth: Authentication, pageable: Pageable) = service.getAll(auth, pageable)

    @Get("/{id}/address")
    fun getAddress(auth: Authentication, id: Long) = service.getAddress(auth, id)

    @Get("/role")
    fun getRoles(auth: Authentication) = service.getRoles(auth)

    @Post()
    fun create(auth: Authentication, @Body request: SiteChangeRequest) = service.create(auth, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: SiteChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)

    @Get("/{id}/group")
    fun getGroups(auth: Authentication, id: Long) = service.getGroups(auth, id)

    @Put("/{id}/group/{groupId}")
    fun assignGroup(auth: Authentication, id: Long, groupId: Long, @Body value: PatchRequest<Boolean>) = service.assignGroup(auth, id, groupId, value.value)

    @Delete("/{id}/group/{groupId}")
    fun revokeGroup(auth: Authentication, id: Long, groupId: Long) = service.revokeGroup(auth, id, groupId)

    @Get("/{id}/room")
    fun getRooms(auth: Authentication, id: Long) = service.getRooms(auth, id)

    @Post("/{id}/room")
    fun createRoom(auth: Authentication, id: Long, @Body request: RoomChangeRequest) = service.createRoom(auth, id, request)

    @Put("/{id}/room/{roomId}")
    fun updateRoom(auth: Authentication, id: Long, roomId: Long, @Body request: RoomChangeRequest) = service.updateRoom(auth, id, roomId, request)

    @Delete("/{id}/room/{roomId}")
    fun deleteRoom(auth: Authentication, id: Long, roomId: Long) = service.deleteRoom(auth, id, roomId)

    @Get("/{id}/room/{roomId}/group")
    fun getRoomGroups(auth: Authentication, id: Long, roomId: Long) = service.getRoomGroups(auth, id, roomId)

    @Put("/{id}/room/{roomId}/group/{groupId}")
    fun assignRoomGroup(auth: Authentication, id: Long, roomId: Long, groupId: Long) = service.assignRoomGroup(auth, id, roomId, groupId)

    @Delete("/{id}/room/{roomId}/group/{groupId}")
    fun revokeRoomGroup(auth: Authentication, id: Long, roomId: Long, groupId: Long) = service.revokeRoomGroup(auth, id, roomId, groupId)

    @Get("/{id}/venue")
    fun getVenues(auth: Authentication, id: Long) = service.getVenues(auth, id)

    @Put("/{id}/room/{roomId}/venue")
    fun updateVenue(auth: Authentication, id: Long, roomId: Long, @Body request: VenueChangeRequest) = service.updateVenue(auth, id, roomId, request)

    @Get("/{id}/room/{roomId}/venue/usage")
    fun getVenueUsage(auth: Authentication, id: Long, roomId: Long) = service.getVenueUsage(auth, id, roomId)

    @Delete("/{id}/room/{roomId}/venue")
    fun deleteVenue(auth: Authentication, id: Long, roomId: Long) = service.deleteVenue(auth, id, roomId)

    @Get("/{id}/room/{roomId}/venue/group")
    fun getVenueGroups(auth: Authentication, id: Long, roomId: Long) = service.getVenueGroups(auth, id, roomId)

    @Delete("/{id}/room/{roomId}/venue/group")
    fun openVenue(auth: Authentication, id: Long, roomId: Long) = service.openVenue(auth, id, roomId)

    @Put("/{id}/room/{roomId}/venue/group/{groupId}")
    fun assignVenueGroup(auth: Authentication, id: Long, roomId: Long, groupId: Long) = service.assignVenueGroup(auth, id, roomId, groupId)

    @Delete("/{id}/room/{roomId}/venue/group/{groupId}")
    fun revokeVenueGroup(auth: Authentication, id: Long, roomId: Long, groupId: Long) = service.revokeVenueGroup(auth, id, roomId, groupId)

    @Get("/{id}/permission")
    fun getPermissionSets(auth: Authentication, id: Long) = service.getPermissionSets(auth, id)

    @Post("/{id}/permission")
    fun createPermissionSet(auth: Authentication, id: Long, @Body request: PermissionSetChangeRequest) = service.createPermissionSet(auth, id, request)

    @Put("/{id}/permission/{permissionSetId}")
    fun updatePermissionSet(auth: Authentication, id: Long, permissionSetId: Long, @Body request: PermissionSetChangeRequest) = service.updatePermissionSet(auth, id, permissionSetId, request)

    @Delete("/{id}/permission/{permissionSetId}")
    fun deletePermissionSet(auth: Authentication, id: Long, permissionSetId: Long) = service.deletePermissionSet(auth, id, permissionSetId)

    @Get("/{id}/permission/{permissionSetId}/account")
    fun getAccounts(auth: Authentication, id: Long, permissionSetId: Long) = service.getAccounts(auth, id, permissionSetId)

    @Put("/{id}/permission/{permissionSetId}/account/{accountId}")
    fun assignAccount(auth: Authentication, id: Long, permissionSetId: Long, accountId: Long) = service.assignAccount(auth, id, permissionSetId, accountId)

    @Delete("/{id}/permission/{permissionSetId}/account/{accountId}")
    fun revokeAccount(auth: Authentication, id: Long, permissionSetId: Long, accountId: Long) = service.revokeAccount(auth, id, permissionSetId, accountId)

    @Get("/{id}/permission/{permissionSetId}/group")
    fun getGroups(auth: Authentication, id: Long, permissionSetId: Long) = service.getGroups(auth, id, permissionSetId)

    @Put("/{id}/permission/{permissionSetId}/group/{groupId}")
    fun assignGroup(auth: Authentication, id: Long, permissionSetId: Long, groupId: Long) = service.assignGroup(auth, id, permissionSetId, groupId)

    @Delete("/{id}/permission/{permissionSetId}/group/{groupId}")
    fun revokeGroup(auth: Authentication, id: Long, permissionSetId: Long, groupId: Long) = service.revokeGroup(auth, id, permissionSetId, groupId)
}
