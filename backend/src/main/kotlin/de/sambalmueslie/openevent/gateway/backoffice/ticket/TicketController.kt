package de.sambalmueslie.openevent.gateway.backoffice.ticket

import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/registration/{id}/ticket")
@Tag(name = "BACKOFFICE Ticket API")
class TicketController(private val service: TicketGuardService) {

    @Get
    fun getAll(auth: Authentication, id: Long) = service.getAll(auth, id)

    @Post("/revoke")
    fun revokeTickets(auth: Authentication, id: Long, @Body request: TicketRevokeRequest) = service.revokeTickets(auth, id, request)
}
