package de.sambalmueslie.openevent.gateway.external.participant

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Put
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/external/participant")
@Tag(name = "Public Participant API")
@RequiresModule(EventModule.KEY)
@Secured(SecurityRule.IS_ANONYMOUS)
class ParticipantController(private val service: ExternalParticipantReviewService) {

    @Get("/{token}")
    fun get(token: String) = service.get(token)

    @Put("/{token}/trust")
    fun setTrust(token: String, @Body request: PatchRequest<ParticipantTrust>) = service.setTrust(token, request.value)

    @Put("/{token}/reject")
    fun reject(token: String) = service.reject(token)
}
