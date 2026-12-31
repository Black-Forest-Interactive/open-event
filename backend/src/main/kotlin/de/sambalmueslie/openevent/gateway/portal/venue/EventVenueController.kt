package de.sambalmueslie.openevent.gateway.portal.venue

import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag
import java.time.LocalDateTime

@Controller("/api/portal")
@Tag(name = "APP Event Venue API")
@RequiresModule(EventModule.KEY, GroupModule.KEY, SiteModule.KEY)
class EventVenueController(private val service: EventVenueGuardService) {

    @Get("/venue")
    fun getOptions(auth: Authentication) = service.getOptions(auth)

    @Get("/venue/{id}/availability")
    fun getAvailability(
        auth: Authentication,
        id: Long,
        @QueryValue start: LocalDateTime,
        @QueryValue finish: LocalDateTime,
        @QueryValue groupId: Long?,
        @QueryValue eventId: Long?,
        @QueryValue setupMinutes: Int?,
        @QueryValue teardownMinutes: Int?,
    ) =
        service.getAvailability(auth, id, start, finish, groupId, eventId, setupMinutes, teardownMinutes)

    @Get("/event/{id}/venue")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Put("/event/{id}/venue")
    fun assign(auth: Authentication, id: Long, @Body request: EventVenueChangeRequest) = service.assign(auth, id, request)

    @Delete("/event/{id}/venue")
    fun revoke(auth: Authentication, id: Long) = service.revoke(auth, id)
}
