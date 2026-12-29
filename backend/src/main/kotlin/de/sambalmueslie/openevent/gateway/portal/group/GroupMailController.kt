package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailRequest
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.core.annotation.Nullable
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/group/{id}/mail")
@Tag(name = "APP Group Mail API")
@RequiresModule(GroupModule.KEY)
class GroupMailController(private val service: GroupMailGuardService) {

    @Get()
    fun getOptions(auth: Authentication, id: Long, @Nullable @QueryValue appointmentId: Long?) = service.getOptions(auth, id, appointmentId)

    @Post()
    fun send(auth: Authentication, id: Long, @Body request: GroupMailRequest) = service.send(auth, id, request)
}
