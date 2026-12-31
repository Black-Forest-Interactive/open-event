package de.sambalmueslie.openevent.gateway.backoffice.site

import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.eventvenue.EventPlaceService
import de.sambalmueslie.openevent.core.module.eventvenue.EventVenueService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.VenueAccessService
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.SiteChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutCrudService
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
import de.sambalmueslie.openevent.core.module.worship.service.WorshipService
import de.sambalmueslie.openevent.core.module.worship.song.SongFolderService
import de.sambalmueslie.openevent.core.module.worship.song.SongService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class SiteGuardService(
    private val service: SiteCrudService,
    private val roomService: RoomCrudService,
    private val roomAccessService: RoomAccessService,
    private val venueService: VenueCrudService,
    private val venueAccessService: VenueAccessService,
    private val permissionSetService: PermissionSetCrudService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
    private val layoutService: VenueLayoutCrudService,
    private val placeService: EventPlaceService,
    private val eventVenueService: EventVenueService,
    private val songService: SongService,
    private val folderService: SongFolderService,
    private val worshipService: WorshipService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "site.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Site API")

    fun get(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id) }

    fun getAll(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_ADMIN) { service.getAll(pageable) }

    fun getAddress(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id)?.let { service.getAddress(it) } }

    fun getRoles(auth: Authentication) = auth.checkPermission(PERMISSION_ADMIN) { service.getRoles() }

    fun create(auth: Authentication, request: SiteChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceCreate(auth, request) { service.create(accountService.find(auth), request) }
        }

    fun update(auth: Authentication, id: Long, request: SiteChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceUpdate(auth, request) { service.update(accountService.find(auth), id, request) }
        }

    fun delete(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id)?.also { site ->
                if (groupService.getBySite(site).isNotEmpty()) throw InvalidRequestException("Site $id still has groups")
                if (songService.hasSongs(site)) throw InvalidRequestException("Site $id still has songs")
                if (worshipService.hasServices(site)) throw InvalidRequestException("Site $id still has services")
                validateUnused(getLayouts(roomService.get(site)))
            }
            logger.traceDelete(auth) {
                val account = accountService.find(auth)
                site?.let { folderService.deleteAll(account, it) }
                service.delete(account, id)
            }
        }

    fun getGroups(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id)?.let { groupService.getBySite(it) } }

    fun assignGroup(auth: Authentication, id: Long, groupId: Long, visibleForAll: Boolean) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_GROUP_ADDED, id.toString(), groupId) {
                groupService.assign(group, site, visibleForAll)
                site
            }
            groupService.getBySite(site)
        }

    fun revokeGroup(auth: Authentication, id: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            val group = groupService.get(groupId)?.takeIf { groupService.getSite(it)?.siteId == site.id } ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_GROUP_REMOVED, id.toString(), groupId) {
                groupService.revokeSite(group)
                site
            }
            groupService.getBySite(site)
        }

    fun getRooms(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id)?.let { roomService.get(it) } }

    fun createRoom(auth: Authentication, id: Long, request: RoomChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            logger.traceCreate(auth, request) { roomService.create(accountService.find(auth), site, request) }
        }

    fun updateRoom(auth: Authentication, id: Long, roomId: Long, request: RoomChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val room = findRoom(id, roomId) ?: return@checkPermission null
            logger.traceUpdate(auth, request) { roomService.update(accountService.find(auth), room.id, request) }
        }

    fun deleteRoom(auth: Authentication, id: Long, roomId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val room = findRoom(id, roomId) ?: return@checkPermission null
            validateUnused(getLayouts(listOf(room)))
            logger.traceDelete(auth) { roomService.delete(accountService.find(auth), room.id) }
        }

    fun getRoomGroups(auth: Authentication, id: Long, roomId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findRoom(id, roomId)?.let { roomAccessService.getGroups(it) } }

    fun assignRoomGroup(auth: Authentication, id: Long, roomId: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val room = findRoom(id, roomId) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_ROOM_GROUP_ADDED, roomId.toString(), groupId) {
                roomAccessService.assign(room, group)
                room
            }
            roomAccessService.getGroups(room)
        }

    fun revokeRoomGroup(auth: Authentication, id: Long, roomId: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val room = findRoom(id, roomId) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_ROOM_GROUP_REMOVED, roomId.toString(), groupId) {
                roomAccessService.revoke(room, group)
                room
            }
            roomAccessService.getGroups(room)
        }

    fun getVenues(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { service.get(id)?.let { venueService.getByRooms(roomService.get(it)) } }

    fun updateVenue(auth: Authentication, id: Long, roomId: Long, request: VenueChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val room = findRoom(id, roomId) ?: return@checkPermission null
            val venue = venueService.findByRoom(room)
            if (venue == null) {
                logger.traceCreate(auth, request) { venueService.create(accountService.find(auth), room, request) }
            } else {
                logger.traceUpdate(auth, request) { venueService.update(accountService.find(auth), venue.id, request) }
            }
        }

    fun getVenueUsage(auth: Authentication, id: Long, roomId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findVenue(id, roomId)?.let { VenueUsage(eventVenueService.countUpcoming(it)) } }

    fun deleteVenue(auth: Authentication, id: Long, roomId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val venue = findVenue(id, roomId) ?: return@checkPermission null
            validateUnused(layoutService.get(venue))
            logger.traceDelete(auth) {
                eventVenueService.cancelBookings(venue)
                venueService.delete(accountService.find(auth), venue.id)
            }
        }

    fun getVenueGroups(auth: Authentication, id: Long, roomId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findVenue(id, roomId)?.let { venueAccessService.getAccess(it) } }

    fun openVenue(auth: Authentication, id: Long, roomId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val venue = findVenue(id, roomId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_VENUE_OPENED, venue.id.toString()) {
                venueAccessService.open(venue)
                venue
            }
            venueAccessService.getAccess(venue)
        }

    fun assignVenueGroup(auth: Authentication, id: Long, roomId: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val venue = findVenue(id, roomId) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_VENUE_GROUP_ADDED, venue.id.toString(), groupId) {
                venueAccessService.assign(venue, group)
                venue
            }
            venueAccessService.getAccess(venue)
        }

    fun revokeVenueGroup(auth: Authentication, id: Long, roomId: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val venue = findVenue(id, roomId) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_VENUE_GROUP_REMOVED, venue.id.toString(), groupId) {
                venueAccessService.revoke(venue, group)
                venue
            }
            venueAccessService.getAccess(venue)
        }

    fun getPermissionSets(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id)?.let { service.getPermissionSets(it) } }

    fun createPermissionSet(auth: Authentication, id: Long, request: PermissionSetChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            logger.traceCreate(auth, request) { service.createPermissionSet(accountService.find(auth), site, request) }
        }

    fun updatePermissionSet(auth: Authentication, id: Long, permissionSetId: Long, request: PermissionSetChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.UPDATE, permissionSetId.toString(), request) {
                service.updatePermissionSet(accountService.find(auth), site, permissionSetId, request)
            }
        }

    fun deletePermissionSet(auth: Authentication, id: Long, permissionSetId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            logger.traceDelete(auth) { service.deletePermissionSet(accountService.find(auth), site, permissionSetId) }
        }

    fun getAccounts(auth: Authentication, id: Long, permissionSetId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findPermissionSet(id, permissionSetId)?.let { findAccounts(it) } }

    fun assignAccount(auth: Authentication, id: Long, permissionSetId: Long, accountId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val permissionSet = findPermissionSet(id, permissionSetId) ?: return@checkPermission null
            val account = accountService.get(accountId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_PERMISSION_ACCOUNT_ADDED, permissionSetId.toString(), accountId) {
                permissionSetService.assign(permissionSet, account)
                permissionSet
            }
            findAccounts(permissionSet)
        }

    fun revokeAccount(auth: Authentication, id: Long, permissionSetId: Long, accountId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val permissionSet = findPermissionSet(id, permissionSetId) ?: return@checkPermission null
            val account = accountService.get(accountId) ?: return@checkPermission null
            val groups = groupService.getProvidingGroups(permissionSet)[accountId].orEmpty()
            if (groups.isNotEmpty()) throw InvalidRequestException("Permission set $permissionSetId is provided by ${groups.joinToString { it.title }}")
            logger.traceAction(auth, AuditAction.SITE_PERMISSION_ACCOUNT_REMOVED, permissionSetId.toString(), accountId) {
                permissionSetService.revoke(permissionSet, account)
                permissionSet
            }
            findAccounts(permissionSet)
        }

    fun getGroups(auth: Authentication, id: Long, permissionSetId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findPermissionSet(id, permissionSetId)?.let { groupService.getByPermissionSet(it) } }

    fun assignGroup(auth: Authentication, id: Long, permissionSetId: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val permissionSet = findPermissionSet(id, permissionSetId) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_PERMISSION_GROUP_ADDED, permissionSetId.toString(), groupId) {
                groupService.assign(group, permissionSet)
                permissionSet
            }
            groupService.getByPermissionSet(permissionSet)
        }

    fun revokeGroup(auth: Authentication, id: Long, permissionSetId: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val permissionSet = findPermissionSet(id, permissionSetId) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_PERMISSION_GROUP_REMOVED, permissionSetId.toString(), groupId) {
                groupService.revoke(group, permissionSet)
                permissionSet
            }
            groupService.getByPermissionSet(permissionSet)
        }

    private fun findRoom(id: Long, roomId: Long): Room? {
        return roomService.get(roomId)?.takeIf { it.siteId == id }
    }

    private fun findVenue(id: Long, roomId: Long): Venue? {
        return findRoom(id, roomId)?.let { venueService.findByRoom(it) }
    }

    private fun findPermissionSet(id: Long, permissionSetId: Long): PermissionSet? {
        val site = service.get(id) ?: return null
        return service.getPermissionSet(site, permissionSetId)
    }

    private fun findAccounts(permissionSet: PermissionSet): List<PermissionSetAccount> {
        val groups = groupService.getProvidingGroups(permissionSet)
        return permissionSetService.getAccounts(permissionSet).map { PermissionSetAccount(accountService.getInfo(it), groups[it.id].orEmpty()) }
    }

    private fun getLayouts(rooms: List<Room>): List<VenueLayout> {
        return venueService.getByRooms(rooms).flatMap { layoutService.get(it) }
    }

    private fun validateUnused(layouts: List<VenueLayout>) {
        if (placeService.isBooked(layouts)) throw InvalidRequestException("Places are already booked")
    }
}
