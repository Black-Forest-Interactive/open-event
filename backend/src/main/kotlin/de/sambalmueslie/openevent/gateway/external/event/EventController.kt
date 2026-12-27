package de.sambalmueslie.openevent.gateway.external.event

import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.participant.api.*
import de.sambalmueslie.openevent.gateway.RequiresModule
import de.sambalmueslie.openevent.gateway.external.getVisitorId
import io.micronaut.data.model.Pageable
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.*
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/external/event")
@Tag(name = "Public Event API")
@RequiresModule(EventModule.KEY)
@Secured(SecurityRule.IS_ANONYMOUS)
class EventController(
    private val service: ExternalEventService
) {


    @Post("search")
    fun search(@Body request: PublicEventSearchRequest, @QueryValue key: String, pageable: Pageable) = service.search(request, key, pageable)

    @Get("{id}")
    fun get(id: String, request: HttpRequest<*>) = service.getPublicEvent(id, request.getVisitorId())

    @Get("settings")
    fun getSettings(): EventParticipationSettings = service.getSettings()

    @Post("/{id}/participant")
    fun requestParticipation(id: String, @Body request: ExternalParticipantAddRequest, @QueryValue(defaultValue = "") lang: String): ExternalParticipantChangeResponse =
        service.requestParticipation(id, request, lang)


    @Put("/{id}/participant/{participantId}")
    fun changeParticipation(id: String, participantId: String, @Body request: ExternalParticipantChangeRequest): ExternalParticipantChangeResponse =
        service.changeParticipation(id, participantId, request)

    @Delete("/{id}/participant/{participantId}")
    fun cancelParticipation(id: String, participantId: String): ExternalParticipantChangeResponse = service.cancelParticipation(id, participantId)

    @Post("/{id}/participant/{participantId}/confirm")
    fun confirmParticipation(id: String, participantId: String, @Body request: ExternalParticipantConfirmRequest): ExternalParticipantConfirmResponse =
        service.confirmParticipation(id, participantId, request)


    @Get("{id}/og-preview")
    fun getPreview(id: String): HttpResponse<String> = service.getPublicEventPreview(id)
}