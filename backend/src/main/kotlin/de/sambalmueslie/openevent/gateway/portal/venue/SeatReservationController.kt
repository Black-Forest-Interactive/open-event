package de.sambalmueslie.openevent.gateway.portal.venue

import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketContact
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationChangeRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationPlaceRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Delete
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.http.annotation.Put
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/event/{eventId}/reservation")
@Tag(name = "APP Seat Reservation API")
@RequiresModule(EventModule.KEY, GroupModule.KEY, SiteModule.KEY)
class SeatReservationController(private val service: SeatReservationGuardService) {

    @Get()
    fun getAll(auth: Authentication, eventId: Long) = service.getAll(auth, eventId)

    @Get("/{id}")
    fun get(auth: Authentication, eventId: Long, id: Long) = service.get(auth, eventId, id)

    @Post()
    fun create(auth: Authentication, eventId: Long, @Body request: SeatReservationChangeRequest) = service.create(auth, eventId, request)

    @Put("/{id}")
    fun update(auth: Authentication, eventId: Long, id: Long, @Body request: SeatReservationChangeRequest) = service.update(auth, eventId, id, request)

    @Put("/{id}/place")
    fun setPlaces(auth: Authentication, eventId: Long, id: Long, @Body request: SeatReservationPlaceRequest) = service.setPlaces(auth, eventId, id, request)

    @Post("/{id}/fill")
    fun fill(auth: Authentication, eventId: Long, id: Long) = service.fill(auth, eventId, id)

    @Post("/{id}/ticket")
    fun issueTickets(auth: Authentication, eventId: Long, id: Long, @Body request: TicketContact) = service.issueTickets(auth, eventId, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, eventId: Long, id: Long) = service.delete(auth, eventId, id)
}
