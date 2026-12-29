package de.sambalmueslie.openevent.gateway.portal.venue

import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHoldRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/event/{id}/place")
@Tag(name = "APP Event Place API")
@RequiresModule(EventModule.KEY, GroupModule.KEY, SiteModule.KEY)
class EventPlaceController(private val service: EventPlaceGuardService) {

    @Get()
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Post("/hold")
    fun hold(auth: Authentication, id: Long, @Body request: SeatHoldRequest) = service.hold(auth, id, request)

    @Delete("/hold/{token}")
    fun release(auth: Authentication, id: Long, token: String) = service.release(auth, id, token)
}
