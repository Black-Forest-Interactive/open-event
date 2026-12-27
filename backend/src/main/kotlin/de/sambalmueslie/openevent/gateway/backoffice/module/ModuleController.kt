package de.sambalmueslie.openevent.gateway.backoffice.module

import de.sambalmueslie.openevent.common.PatchRequest
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Put
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/module")
@Tag(name = "BACKOFFICE Module API")
class ModuleController(private val service: ModuleGuardService) {

    @Get()
    fun getAll(auth: Authentication) = service.getAll(auth)

    @Put("/{key}/enabled")
    fun setEnabled(auth: Authentication, key: String, @Body value: PatchRequest<Boolean>) = service.setEnabled(auth, key, value)
}
