package de.sambalmueslie.openevent.gateway.external.venue

import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/external/event/{id}/venue")
@Tag(name = "Public Event Venue API")
@RequiresModule(EventModule.KEY, GroupModule.KEY, SiteModule.KEY)
@Secured(SecurityRule.IS_ANONYMOUS)
class EventVenueController(private val service: ExternalEventVenueService) {

    @Get()
    fun get(id: String) = service.get(id)
}
