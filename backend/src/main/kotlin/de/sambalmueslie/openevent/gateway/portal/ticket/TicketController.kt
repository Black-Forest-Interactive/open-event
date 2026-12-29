package de.sambalmueslie.openevent.gateway.portal.ticket

import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketCheckInRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketNameChangeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Delete
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.http.annotation.Produces
import io.micronaut.http.annotation.Put
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/registration/{id}/ticket")
@Tag(name = "APP Ticket API")
@RequiresModule(EventModule.KEY)
class TicketController(private val service: TicketGuardService) {

    @Get
    fun getAll(auth: Authentication, id: Long) = service.getAll(auth, id)

    @Get("/own")
    fun getOwn(auth: Authentication, id: Long) = service.getOwn(auth, id)

    @Produces(value = [MediaType.APPLICATION_OCTET_STREAM])
    @Get("/own/pdf")
    fun getOwnPdf(auth: Authentication, id: Long) = service.getOwnPdf(auth, id)

    @Post("/return")
    fun returnTickets(auth: Authentication, id: Long, @Body request: TicketRevokeRequest) = service.returnTickets(auth, id, request)

    @Get("/settings")
    fun getSettings(auth: Authentication, id: Long) = service.getSettings(auth, id)

    @Put("/settings")
    fun setSettings(auth: Authentication, id: Long, @Body request: TicketSettings) = service.setSettings(auth, id, request)

    @Get("/check-in")
    fun getAdmission(auth: Authentication, id: Long) = service.getAdmission(auth, id)

    @Post("/check-in")
    fun checkIn(auth: Authentication, id: Long, @Body request: TicketCheckInRequest) = service.checkIn(auth, id, request)

    @Delete("/{ticketId}/check-in")
    fun revertCheckIn(auth: Authentication, id: Long, ticketId: Long) = service.revertCheckIn(auth, id, ticketId)

    @Post("/revoke")
    fun revokeTickets(auth: Authentication, id: Long, @Body request: TicketRevokeRequest) = service.revokeTickets(auth, id, request)

    @Put("/{ticketId}/name")
    fun setName(auth: Authentication, id: Long, ticketId: Long, @Body request: TicketNameChangeRequest) = service.setName(auth, id, ticketId, request)

    @Delete("/{ticketId}")
    fun returnTicket(auth: Authentication, id: Long, ticketId: Long) = service.returnTicket(auth, id, ticketId)
}
