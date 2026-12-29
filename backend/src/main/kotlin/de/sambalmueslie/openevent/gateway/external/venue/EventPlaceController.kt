package de.sambalmueslie.openevent.gateway.external.venue

import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHoldRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/external/event/{id}/place")
@Tag(name = "Public Event Place API")
@RequiresModule(EventModule.KEY, GroupModule.KEY, SiteModule.KEY)
@Secured(SecurityRule.IS_ANONYMOUS)
class EventPlaceController(private val service: ExternalEventPlaceService) {

    @Get()
    fun get(id: String) = service.get(id)

    @Post("/hold")
    fun hold(id: String, @Body request: SeatHoldRequest) = service.hold(id, request)

    @Delete("/hold/{token}")
    fun release(id: String, token: String) = service.release(id, token)
}
