package de.sambalmueslie.openevent.gateway.backoffice.responsibility

import de.sambalmueslie.openevent.core.responsibility.api.ResponsibilityChangeRequest
import io.micronaut.data.model.Pageable
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/responsibility")
@Tag(name = "BACKOFFICE Responsibility API")
class ResponsibilityController(private val service: ResponsibilityGuardService) {

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Get()
    fun getAll(auth: Authentication, pageable: Pageable) = service.getAll(auth, pageable)

    @Post()
    fun create(auth: Authentication, @Body request: ResponsibilityChangeRequest) = service.create(auth, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: ResponsibilityChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)
}
