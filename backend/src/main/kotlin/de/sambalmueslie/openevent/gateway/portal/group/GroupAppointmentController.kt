package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.assignment.api.GroupAssignmentChangeRequest
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/group/{id}/appointment")
@Tag(name = "APP Group Appointment API")
@RequiresModule(GroupModule.KEY)
class GroupAppointmentController(private val service: GroupAppointmentGuardService) {

    @Get()
    fun getAppointments(auth: Authentication, id: Long) = service.getAppointments(auth, id)

    @Get("/service")
    fun getServices(auth: Authentication, id: Long) = service.getServices(auth, id)

    @Post()
    fun create(auth: Authentication, id: Long, @Body request: GroupAppointmentChangeRequest) = service.create(auth, id, request)

    @Put("/{appointmentId}")
    fun update(auth: Authentication, id: Long, appointmentId: Long, @Body request: GroupAppointmentChangeRequest) = service.update(auth, id, appointmentId, request)

    @Delete("/{appointmentId}")
    fun cancel(auth: Authentication, id: Long, appointmentId: Long) = service.cancel(auth, id, appointmentId)

    @Post("/{appointmentId}/reminder")
    fun askOpen(auth: Authentication, id: Long, appointmentId: Long) = service.askOpen(auth, id, appointmentId)

    @Get("/{appointmentId}/answer")
    fun getAnswers(auth: Authentication, id: Long, appointmentId: Long) = service.getAnswers(auth, id, appointmentId)

    @Put("/{appointmentId}/answer")
    fun answer(auth: Authentication, id: Long, appointmentId: Long, @Body request: AppointmentAnswerRequest) = service.answer(auth, id, appointmentId, request)

    @Put("/{appointmentId}/assignment")
    fun assign(auth: Authentication, id: Long, appointmentId: Long, @Body requests: List<GroupAssignmentChangeRequest>) = service.assign(auth, id, appointmentId, requests)
}
