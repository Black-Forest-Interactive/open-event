package de.sambalmueslie.openevent.gateway.backoffice.site

import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutCopyRequest
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/site/{id}/room/{roomId}/venue/layout")
@Tag(name = "BACKOFFICE Venue Layout API")
class VenueLayoutController(private val service: VenueLayoutGuardService) {
    @Get()
    fun getAll(auth: Authentication, id: Long, roomId: Long) = service.getAll(auth, id, roomId)

    @Get("/{layoutId}")
    fun get(auth: Authentication, id: Long, roomId: Long, layoutId: Long) = service.get(auth, id, roomId, layoutId)

    @Post()
    fun create(auth: Authentication, id: Long, roomId: Long, @Body request: VenueLayoutChangeRequest) = service.create(auth, id, roomId, request)

    @Get("/{layoutId}/usage")
    fun getUsage(auth: Authentication, id: Long, roomId: Long, layoutId: Long) = service.getUsage(auth, id, roomId, layoutId)

    @Put("/{layoutId}")
    fun update(auth: Authentication, id: Long, roomId: Long, layoutId: Long, @Body request: VenueLayoutChangeRequest) = service.update(auth, id, roomId, layoutId, request)

    @Put("/{layoutId}/default")
    fun setDefault(auth: Authentication, id: Long, roomId: Long, layoutId: Long) = service.setDefault(auth, id, roomId, layoutId)

    @Post("/{layoutId}/copy")
    fun copy(auth: Authentication, id: Long, roomId: Long, layoutId: Long, @Body request: VenueLayoutCopyRequest) = service.copy(auth, id, roomId, layoutId, request)

    @Delete("/{layoutId}")
    fun delete(auth: Authentication, id: Long, roomId: Long, layoutId: Long) = service.delete(auth, id, roomId, layoutId)
}
