package de.sambalmueslie.openevent.gateway.portal.registration

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantAddRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateResponse
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationDetails
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/registration")
@Tag(name = "APP Registration API")
@RequiresModule(EventModule.KEY)
class RegistrationController(private val service: RegistrationGuardService) {


    @Get("/{id}/participant")
    fun getParticipants(auth: Authentication, id: Long): List<Participant> = service.getParticipants(auth, id)

    @Post("/{id}/participant")
    fun addParticipant(auth: Authentication, id: Long, @Body request: ParticipateRequest): ParticipateResponse? = service.addParticipant(auth, id, request)

    @Put("/{id}/participant")
    fun changeParticipant(auth: Authentication, id: Long, @Body request: ParticipateRequest): ParticipateResponse? = service.changeParticipant(auth, id, request)

    @Delete("/{id}/participant")
    fun removeParticipant(auth: Authentication, id: Long): ParticipateResponse? = service.removeParticipant(auth, id)

    @Post("/{id}/participant/cancel")
    fun cancelParticipant(auth: Authentication, id: Long, @Body request: ParticipantCancelRequest): ParticipateResponse? = service.cancelParticipant(auth, id, request)

    @Post("/{id}/participant/manual")
    fun moderationParticipateManual(auth: Authentication, id: Long, @Body request: ParticipantAddRequest): ParticipateResponse? = service.moderationParticipateManual(auth, id, request)

    @Put("/{id}/participant/{participantId}")
    fun moderationChangeParticipant(auth: Authentication, id: Long, participantId: Long, @Body request: ParticipateRequest): ParticipateResponse? =
        service.moderationChangeParticipant(auth, id, participantId, request)

    @Put("/{id}/participant/{participantId}/trust")
    fun setTrust(auth: Authentication, id: Long, participantId: Long, @Body request: PatchRequest<ParticipantTrust>): Participant? = service.setTrust(auth, id, participantId, request.value)

    @Delete("/{id}/participant/{participantId}")
    fun moderationRemoveParticipant(auth: Authentication, id: Long, participantId: Long): ParticipateResponse? = service.moderationRemoveParticipant(auth, id, participantId)

    @Post("/{id}/participant/{participantId}/cancel")
    fun moderationCancelParticipant(auth: Authentication, id: Long, participantId: Long, @Body request: ParticipantCancelRequest): ParticipateResponse? =
        service.moderationRemoveParticipant(auth, id, participantId, request)

    @Get("{id}/details")
    fun getDetails(auth: Authentication, id: Long): RegistrationDetails? = service.getDetails(auth, id)
}