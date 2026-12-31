package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/group/event")
@Tag(name = "APP Group Event API")
@RequiresModule(GroupModule.KEY, EventModule.KEY)
class GroupEventController(private val service: GroupEventGuardService) {

    @Get("/host")
    fun getOptions(auth: Authentication) = service.getOptions(auth)

    @Get("/{eventId}/host")
    fun getHost(auth: Authentication, eventId: Long) = service.getHost(auth, eventId)

    @Put("/{eventId}/host")
    fun setHost(auth: Authentication, eventId: Long, @Body groupId: PatchRequest<Long>) = service.setHost(auth, eventId, groupId.value)

    @Delete("/{eventId}/host")
    fun clearHost(auth: Authentication, eventId: Long) = service.clearHost(auth, eventId)

}
