package de.sambalmueslie.openevent.gateway.backoffice.account

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.infrastructure.keycloak.api.KeycloakUserChangeRequest
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.http.annotation.Put
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/account/{id}/idp")
@Tag(name = "BACKOFFICE Account IDP API")
class AccountIdpController(private val service: AccountIdpGuardService) {

    @Get()
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Put()
    fun update(auth: Authentication, id: Long, @Body request: KeycloakUserChangeRequest) = service.update(auth, id, request)

    @Put("/group")
    fun setGroups(auth: Authentication, id: Long, @Body request: PatchRequest<Set<String>>) = service.setGroups(auth, id, request.value)

    @Put("/enabled")
    fun syncEnabled(auth: Authentication, id: Long) = service.syncEnabled(auth, id)

    @Post("/verification")
    fun sendVerification(auth: Authentication, id: Long) = service.sendVerification(auth, id)

    @Post("/password")
    fun sendPasswordReset(auth: Authentication, id: Long) = service.sendPasswordReset(auth, id)

    @Post("/logout")
    fun logout(auth: Authentication, id: Long) = service.logout(auth, id)
}
