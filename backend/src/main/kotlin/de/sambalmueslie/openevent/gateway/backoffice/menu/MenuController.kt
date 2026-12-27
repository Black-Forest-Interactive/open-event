package de.sambalmueslie.openevent.gateway.backoffice.menu

import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import de.sambalmueslie.openevent.core.platform.menu.api.MenuLayoutChangeRequest
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Delete
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Put
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/menu")
@Tag(name = "BACKOFFICE Menu API")
class MenuController(private val service: MenuGuardService) {

    @Get()
    fun get(auth: Authentication) = service.get(auth)

    @Get("/{app}/layout")
    fun getLayout(auth: Authentication, app: MenuApp) = service.getLayout(auth, app)

    @Put("/{app}/layout")
    fun updateLayout(auth: Authentication, app: MenuApp, @Body request: MenuLayoutChangeRequest) = service.updateLayout(auth, app, request)

    @Delete("/{app}/layout")
    fun resetLayout(auth: Authentication, app: MenuApp) = service.resetLayout(auth, app)
}
