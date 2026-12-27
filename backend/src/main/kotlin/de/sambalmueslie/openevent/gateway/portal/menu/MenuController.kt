package de.sambalmueslie.openevent.gateway.portal.menu

import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/menu")
@Tag(name = "APP Menu API")
class MenuController(private val service: MenuGuardService) {

    @Get()
    fun get(auth: Authentication) = service.get(auth)
}
