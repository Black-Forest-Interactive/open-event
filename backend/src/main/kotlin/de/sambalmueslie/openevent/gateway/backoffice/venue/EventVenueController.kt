package de.sambalmueslie.openevent.gateway.backoffice.venue

import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueChangeRequest
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag
import java.time.LocalDateTime

@Controller("/api/backoffice")
@Tag(name = "BACKOFFICE Event Venue API")
class EventVenueController(private val service: EventVenueGuardService) {

    @Get("/venue")
    fun getOptions(auth: Authentication, @QueryValue accountId: Long) = service.getOptions(auth, accountId)

    @Get("/venue/{id}/availability")
    fun getAvailability(
        auth: Authentication,
        id: Long,
        @QueryValue accountId: Long,
        @QueryValue start: LocalDateTime,
        @QueryValue finish: LocalDateTime,
        @QueryValue groupId: Long?,
        @QueryValue eventId: Long?,
        @QueryValue setupMinutes: Int?,
        @QueryValue teardownMinutes: Int?,
    ) =
        service.getAvailability(auth, id, accountId, start, finish, groupId, eventId, setupMinutes, teardownMinutes)

    @Get("/event/{id}/venue")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Put("/event/{id}/venue")
    fun assign(auth: Authentication, id: Long, @Body request: EventVenueChangeRequest) = service.assign(auth, id, request)

    @Delete("/event/{id}/venue")
    fun revoke(auth: Authentication, id: Long) = service.revoke(auth, id)
}
