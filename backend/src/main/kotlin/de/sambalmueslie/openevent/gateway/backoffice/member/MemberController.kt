package de.sambalmueslie.openevent.gateway.backoffice.member

import de.sambalmueslie.openevent.core.module.group.search.api.MemberSearchRequest
import io.micronaut.data.model.Pageable
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/member")
@Tag(name = "BACKOFFICE Member API")
class MemberController(private val service: MemberGuardService) {

    @Post("/search")
    fun search(auth: Authentication, @Body request: MemberSearchRequest, pageable: Pageable) = service.search(auth, request, pageable)
}
