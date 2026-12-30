package de.sambalmueslie.openevent.gateway.portal.visit

import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Put
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/visit")
@Tag(name = "APP Visit API")
@RequiresModule(SiteModule.KEY)
class VisitController(private val service: VisitGuardService) {

    @Put("/{token}")
    fun visit(auth: Authentication, token: String) = service.visit(auth, token)
}
