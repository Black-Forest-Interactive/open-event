package de.sambalmueslie.openevent.gateway.portal.room

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeriesChangeRequest
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag
import java.time.LocalDate

@Controller("/api/portal/room")
@Tag(name = "APP Room API")
@RequiresModule(GroupModule.KEY, SiteModule.KEY)
class RoomController(private val service: RoomGuardService) {

    @Get()
    fun getAll(auth: Authentication) = service.getAll(auth)

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Get("/{id}/booking")
    fun getBookings(auth: Authentication, id: Long, @QueryValue from: LocalDate, @QueryValue to: LocalDate) = service.getBookings(auth, id, from, to)

    @Get("/booking/own")
    fun getOwnBookings(auth: Authentication) = service.getOwnBookings(auth)

    @Get("/request")
    fun getRequests(auth: Authentication) = service.getRequests(auth)

    @Post("/{id}/group/{groupId}/booking")
    fun createBooking(auth: Authentication, id: Long, groupId: Long, @Body request: RoomBookingChangeRequest) = service.createBooking(auth, id, groupId, request)

    @Put("/booking/{bookingId}/confirm")
    fun confirmBooking(auth: Authentication, bookingId: Long) = service.confirmBooking(auth, bookingId)

    @Put("/booking/{bookingId}/reject")
    fun rejectBooking(auth: Authentication, bookingId: Long, @Body reason: PatchRequest<String>) = service.rejectBooking(auth, bookingId, reason.value)

    @Delete("/booking/{bookingId}")
    fun cancelBooking(auth: Authentication, bookingId: Long) = service.cancelBooking(auth, bookingId)

    @Post("/{id}/series/preview")
    fun previewSeries(auth: Authentication, id: Long, @Body request: RoomBookingSeriesChangeRequest) = service.previewSeries(auth, id, request)

    @Post("/{id}/group/{groupId}/series")
    fun createSeries(auth: Authentication, id: Long, groupId: Long, @Body request: RoomBookingSeriesChangeRequest) = service.createSeries(auth, id, groupId, request)

    @Put("/series/{seriesId}/confirm")
    fun confirmSeries(auth: Authentication, seriesId: Long) = service.confirmSeries(auth, seriesId)

    @Put("/series/{seriesId}/reject")
    fun rejectSeries(auth: Authentication, seriesId: Long, @Body reason: PatchRequest<String>) = service.rejectSeries(auth, seriesId, reason.value)

    @Delete("/series/{seriesId}")
    fun cancelSeries(auth: Authentication, seriesId: Long) = service.cancelSeries(auth, seriesId)
}
