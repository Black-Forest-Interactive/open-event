package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.announcement.api.AnnouncementChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupSiteChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberAddRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberSharingRequest
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.data.model.Pageable
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/group")
@Tag(name = "APP Group API")
@RequiresModule(GroupModule.KEY)
class GroupController(private val service: GroupGuardService) {

    @Get()
    fun getAll(auth: Authentication, pageable: Pageable) = service.getAll(auth, pageable)

    @Post("/search")
    fun search(auth: Authentication, @Body request: GroupSearchRequest, pageable: Pageable) = service.search(auth, request, pageable)

    @Get("/own")
    fun getOwn(auth: Authentication) = service.getOwn(auth)

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Post()
    fun create(auth: Authentication, @Body request: GroupChangeRequest) = service.create(auth, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: GroupChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)

    @Get("/site")
    fun getSites(auth: Authentication) = service.getSites(auth)

    @Post("/site/{siteId}")
    fun createInSite(auth: Authentication, siteId: Long, @Body request: GroupChangeRequest) = service.create(auth, siteId, request)

    @Put("/{id}/site")
    fun setSite(auth: Authentication, id: Long, @Body request: GroupSiteChangeRequest) = service.setSite(auth, id, request)

    @Delete("/{id}/site")
    fun removeSite(auth: Authentication, id: Long) = service.removeSite(auth, id)

    @Get("/{id}/invitation")
    fun getInvitation(auth: Authentication, id: Long) = service.getInvitation(auth, id)

    @Post("/{id}/invitation")
    fun createInvitation(auth: Authentication, id: Long) = service.createInvitation(auth, id)

    @Delete("/{id}/invitation")
    fun revokeInvitation(auth: Authentication, id: Long) = service.revokeInvitation(auth, id)

    @Get("/invitation/{token}")
    fun findInvitation(auth: Authentication, token: String) = service.findInvitation(auth, token)

    @Post("/invitation/{token}")
    fun acceptInvitation(auth: Authentication, token: String) = service.acceptInvitation(auth, token)

    @Get("/{id}/member")
    fun getMembers(auth: Authentication, id: Long) = service.getMembers(auth, id)

    @Post("/{id}/member")
    fun join(auth: Authentication, id: Long, @Body request: MemberJoinRequest) = service.join(auth, id, request)

    @Delete("/{id}/member")
    fun leave(auth: Authentication, id: Long) = service.leave(auth, id)

    @Put("/{id}/member/sharing")
    fun updateSharing(auth: Authentication, id: Long, @Body request: MemberSharingRequest) = service.updateSharing(auth, id, request)

    @Put("/{id}/member/address")
    fun setAddress(auth: Authentication, id: Long, @Body value: PatchRequest<Long>) = service.setAddress(auth, id, value.value)

    @Delete("/{id}/member/address")
    fun clearAddress(auth: Authentication, id: Long) = service.setAddress(auth, id, null)

    @Post("/{id}/member/account")
    fun addMember(auth: Authentication, id: Long, @Body request: MemberAddRequest) = service.addMember(auth, id, request)

    @Delete("/{id}/member/{memberId}")
    fun removeMember(auth: Authentication, id: Long, memberId: Long) = service.removeMember(auth, id, memberId)

    @Put("/{id}/member/{memberId}/confirm")
    fun confirmMember(auth: Authentication, id: Long, memberId: Long) = service.confirmMember(auth, id, memberId)

    @Put("/{id}/member/{memberId}/reject")
    fun rejectMember(auth: Authentication, id: Long, memberId: Long) = service.rejectMember(auth, id, memberId)

    @Put("/{id}/member/{memberId}/role")
    fun setMemberRole(auth: Authentication, id: Long, memberId: Long, @Body value: PatchRequest<MemberRole>) = service.setMemberRole(auth, id, memberId, value.value)

    @Put("/{id}/member/{memberId}/responsibility")
    fun setMemberResponsibilities(auth: Authentication, id: Long, memberId: Long, @Body value: PatchRequest<Set<Long>>) = service.setMemberResponsibilities(auth, id, memberId, value.value)

    @Post("/{id}/schedule")
    fun addSchedule(auth: Authentication, id: Long, @Body request: ScheduleChangeRequest) = service.addSchedule(auth, id, request)

    @Put("/{id}/schedule/{scheduleId}")
    fun updateSchedule(auth: Authentication, id: Long, scheduleId: Long, @Body request: ScheduleChangeRequest) = service.updateSchedule(auth, id, scheduleId, request)

    @Delete("/{id}/schedule/{scheduleId}")
    fun removeSchedule(auth: Authentication, id: Long, scheduleId: Long) = service.removeSchedule(auth, id, scheduleId)

    @Get("/{id}/channel")
    fun getChannels(auth: Authentication, id: Long) = service.getChannels(auth, id)

    @Post("/{id}/channel")
    fun addChannel(auth: Authentication, id: Long, @Body request: ChannelChangeRequest) = service.addChannel(auth, id, request)

    @Put("/{id}/channel/{channelId}")
    fun updateChannel(auth: Authentication, id: Long, channelId: Long, @Body request: ChannelChangeRequest) = service.updateChannel(auth, id, channelId, request)

    @Delete("/{id}/channel/{channelId}")
    fun removeChannel(auth: Authentication, id: Long, channelId: Long) = service.removeChannel(auth, id, channelId)

    @Get("/{id}/reference")
    fun getReferences(auth: Authentication, id: Long) = service.getReferences(auth, id)

    @Post("/{id}/reference")
    fun addReference(auth: Authentication, id: Long, @Body request: ReferenceChangeRequest) = service.addReference(auth, id, request)

    @Put("/{id}/reference")
    fun sortReferences(auth: Authentication, id: Long, @Body referenceIds: List<Long>) = service.sortReferences(auth, id, referenceIds)

    @Put("/{id}/reference/{referenceId}")
    fun updateReference(auth: Authentication, id: Long, referenceId: Long, @Body request: ReferenceChangeRequest) = service.updateReference(auth, id, referenceId, request)

    @Put("/{id}/reference/{referenceId}/published")
    fun setReferencePublished(auth: Authentication, id: Long, referenceId: Long, @Body published: PatchRequest<Boolean>) = service.setReferencePublished(auth, id, referenceId, published.value)

    @Delete("/{id}/reference/{referenceId}")
    fun removeReference(auth: Authentication, id: Long, referenceId: Long) = service.removeReference(auth, id, referenceId)

    @Get("/{id}/event")
    fun getEvents(auth: Authentication, id: Long, pageable: Pageable) = service.getEvents(auth, id, pageable)

    @Get("/{id}/announcement")
    fun getAnnouncements(auth: Authentication, id: Long, pageable: Pageable) = service.getAnnouncements(auth, id, pageable)

    @Post("/{id}/announcement")
    fun addAnnouncement(auth: Authentication, id: Long, @Body request: AnnouncementChangeRequest) = service.addAnnouncement(auth, id, request)

    @Delete("/{id}/announcement/{announcementId}")
    fun removeAnnouncement(auth: Authentication, id: Long, announcementId: Long) = service.removeAnnouncement(auth, id, announcementId)

    @Get("/area")
    fun getAreas(auth: Authentication, pageable: Pageable) = service.getAreas(auth, pageable)

    @Get("/area/{areaId}")
    fun getArea(auth: Authentication, areaId: Long) = service.getArea(auth, areaId)

    @Get("/property")
    fun getProperties(auth: Authentication, pageable: Pageable) = service.getProperties(auth, pageable)

    @Get("/property/{propertyId}")
    fun getProperty(auth: Authentication, propertyId: Long) = service.getProperty(auth, propertyId)

    @Get("/responsibility")
    fun getResponsibilities(auth: Authentication, pageable: Pageable) = service.getResponsibilities(auth, pageable)

    @Get("/responsibility/{responsibilityId}")
    fun getResponsibility(auth: Authentication, responsibilityId: Long) = service.getResponsibility(auth, responsibilityId)
}
