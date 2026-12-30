package de.sambalmueslie.openevent.gateway.backoffice.site

import io.micronaut.http.MediaType
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/site/{id}/visit-code")
@Tag(name = "BACKOFFICE Site Visit Code API")
class SiteVisitCodeController(private val service: SiteVisitCodeGuardService) {

    @Get()
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Post()
    fun create(auth: Authentication, id: Long) = service.create(auth, id)

    @Delete()
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)

    @Produces(value = [MediaType.APPLICATION_OCTET_STREAM])
    @Get("/pdf")
    fun getPdf(auth: Authentication, id: Long) = service.getPdf(auth, id)
}
