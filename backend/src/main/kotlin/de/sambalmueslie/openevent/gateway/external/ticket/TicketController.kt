package de.sambalmueslie.openevent.gateway.external.ticket

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.http.annotation.Put
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/external/ticket")
@Tag(name = "Public Ticket API")
@RequiresModule(EventModule.KEY)
@Secured(SecurityRule.IS_ANONYMOUS)
class TicketController(private val service: ExternalTicketService) {

    @Get("/{token}")
    fun get(token: String) = service.get(token)

    @Put("/{token}/size")
    fun changeSize(token: String, @Body size: PatchRequest<Long>) = service.changeSize(token, size.value)

    @Post("/{token}/cancel")
    fun cancel(token: String, @Body request: TicketRevokeRequest) = service.cancel(token, request)
}
