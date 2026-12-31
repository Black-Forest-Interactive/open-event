package de.sambalmueslie.openevent.gateway.portal.event

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.announcement.api.AnnouncementChangeRequest
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.api.EventCancelRequest
import de.sambalmueslie.openevent.core.module.event.api.EventChangeRequest
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.api.EventUpdateTextRequest
import de.sambalmueslie.openevent.core.module.event.export.EventPosterFormat
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchRequest
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.data.model.Pageable
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.*
import io.micronaut.http.server.types.files.SystemFile
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/event")
@Tag(name = "APP Event API")
@RequiresModule(EventModule.KEY)
class EventController(private val service: EventGuardService) {


    @Post("search")
    fun search(auth: Authentication, @Body request: EventSearchRequest, pageable: Pageable) = service.search(auth, request, pageable)

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Get("/{id}/info")
    fun getInfo(auth: Authentication, id: Long) = service.getInfo(auth, id)

    @Post()
    fun create(auth: Authentication, @Body request: EventChangeRequest) = service.create(auth, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: EventChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)

    @Post("/{id}/cancel")
    fun cancel(auth: Authentication, id: Long, @Body request: EventCancelRequest) = service.cancel(auth, id, request)

    @Put("/{id}/status")
    fun setStatus(auth: Authentication, id: Long, @Body value: EventStatus) = service.setStatus(auth, id, value)

    @Put("/{id}/published")
    fun setPublished(auth: Authentication, id: Long, @Body value: PatchRequest<Boolean>) = service.setPublished(auth, id, value)

    @Put("/{id}/shared")
    fun setShared(auth: Authentication, id: Long, @Body value: PatchRequest<Boolean>) = service.setShared(auth, id, value)

    @Put("/{id}/bookmark")
    fun setBookmarked(auth: Authentication, id: Long) = service.setBookmarked(auth, id)

    @Delete("/{id}/bookmark")
    fun clearBookmarked(auth: Authentication, id: Long) = service.clearBookmarked(auth, id)

    @Put("/{id}/title")
    fun setTitle(auth: Authentication, id: Long, @Body value: PatchRequest<String>) =
        service.setTitle(auth, id, value)

    @Put("/{id}/shortText")
    fun setShortText(auth: Authentication, id: Long, @Body value: PatchRequest<String>) =
        service.setShortText(auth, id, value)

    @Put("/{id}/longText")
    fun setLongText(auth: Authentication, id: Long, @Body value: PatchRequest<String>) =
        service.setLongText(auth, id, value)

    @Put("/{id}/tags")
    fun setTags(auth: Authentication, id: Long, @Body value: PatchRequest<Set<String>>) =
        service.setTags(auth, id, value)

    @Put("/{id}/text")
    fun setText(auth: Authentication, id: Long, @Body request: EventUpdateTextRequest) =
        service.setText(auth, id, request)

    @Put("/{id}/categories")
    fun setCategories(auth: Authentication, id: Long, @Body categoryIds: PatchRequest<Set<Long>>) = service.setCategories(auth, id, categoryIds)

    @Put("/{id}/audiences")
    fun setAudiences(auth: Authentication, id: Long, @Body audienceIds: PatchRequest<Set<Long>>) = service.setAudiences(auth, id, audienceIds)

    @Produces(value = [MediaType.APPLICATION_OCTET_STREAM])
    @Get("/{id}/pdf")
    fun export(auth: Authentication, id: Long, @QueryValue(defaultValue = "A4") format: EventPosterFormat): SystemFile? = service.export(auth, id, format)

    @Get("/{id}/contact")
    fun getContact(auth: Authentication, id: Long) = service.getContact(auth, id)

    @Get("/{id}/announcement")
    fun getAnnouncements(auth: Authentication, id: Long, pageable: Pageable) = service.getAnnouncements(auth, id, pageable)

    @Post("/{id}/announcement")
    fun createAnnouncement(auth: Authentication, id: Long, @Body request: AnnouncementChangeRequest) = service.createAnnouncement(auth, id, request)

    @Delete("/{id}/announcement/{announcementId}")
    fun createAnnouncement(auth: Authentication, id: Long, announcementId: Long) = service.deleteAnnouncement(auth, id, announcementId)
}