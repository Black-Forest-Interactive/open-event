package de.sambalmueslie.openevent.gateway.portal.account

import de.sambalmueslie.openevent.core.base.absence.api.AbsenceChangeRequest
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Delete
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/account/absence")
@Tag(name = "APP Absence API")
class AbsenceController(private val service: AbsenceGuardService) {

    @Get
    fun getUpcoming(auth: Authentication) = service.getUpcoming(auth)

    @Post
    fun create(auth: Authentication, @Body request: AbsenceChangeRequest) = service.create(auth, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)
}
