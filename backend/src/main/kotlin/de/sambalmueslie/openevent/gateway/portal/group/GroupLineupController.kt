package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/lineup")
@Tag(name = "APP Group Lineup API")
@RequiresModule(GroupModule.KEY)
class GroupLineupController(private val service: GroupAppointmentGuardService) {

    @Get()
    fun getLineups(auth: Authentication) = service.getLineups(auth)
}
