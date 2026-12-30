package de.sambalmueslie.openevent.gateway.external.appointment

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Put
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/external/appointment")
@Tag(name = "Public Appointment API")
@RequiresModule(GroupModule.KEY)
@Secured(SecurityRule.IS_ANONYMOUS)
class AppointmentController(private val service: ExternalAppointmentService) {

    @Get("/{token}")
    fun get(token: String) = service.get(token)

    @Put("/{token}/answer")
    fun answer(token: String, @Body answer: PatchRequest<AppointmentAnswer>) = service.answer(token, answer.value)
}
