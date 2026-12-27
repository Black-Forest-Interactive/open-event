package de.sambalmueslie.openevent.gateway.external.room

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Put
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/external/room")
@Tag(name = "Public Room API")
@RequiresModule(GroupModule.KEY, SiteModule.KEY)
@Secured(SecurityRule.IS_ANONYMOUS)
class RoomController(private val service: ExternalRoomService) {

    @Get("/{token}")
    fun get(token: String) = service.get(token)

    @Put("/{token}/confirm")
    fun confirm(token: String) = service.confirm(token)

    @Put("/{token}/reject")
    fun reject(token: String, @Body reason: PatchRequest<String>) = service.reject(token, reason.value)
}
