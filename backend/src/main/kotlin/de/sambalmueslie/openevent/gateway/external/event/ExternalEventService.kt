package de.sambalmueslie.openevent.gateway.external.event

import de.sambalmueslie.openevent.core.base.link.LinkCrudService
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.participant.ExternalParticipantService
import de.sambalmueslie.openevent.core.module.event.participant.api.*
import de.sambalmueslie.openevent.core.module.event.search.EventSearchEntryData
import de.sambalmueslie.openevent.core.module.event.search.EventSearchOperator
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchRequest
import de.sambalmueslie.openevent.core.module.event.share.ShareCrudService
import de.sambalmueslie.openevent.core.module.event.share.api.Share
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.toPublicAccount
import de.sambalmueslie.openevent.infrastructure.metrics.MetricsService
import de.sambalmueslie.openevent.infrastructure.metrics.api.MetricsSource
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.http.HttpResponse
import io.micronaut.http.MediaType
import jakarta.inject.Singleton
import org.jsoup.Jsoup
import org.jsoup.nodes.Entities
import org.slf4j.LoggerFactory

@Singleton
class ExternalEventService(
    private val service: EventCrudService,
    private val shareService: ShareCrudService,
    private val linkService: LinkCrudService,
    private val searchOperator: EventSearchOperator,
    private val participantService: ExternalParticipantService,
    private val settingsService: SettingsService,
    private val accountService: AccountCrudService,
    metrics: MetricsService
) {
    companion object {
        private val logger = LoggerFactory.getLogger(ExternalEventService::class.java)
    }

    private val probe = metrics.getProbe(MetricsSource.EXTERNAL, "EXTERNAL Event API", Event::class)

    fun getPublicEvent(id: String, visitorId: String): PublicEvent? {
        val (share, event) = getEvent(id) ?: return null
        return probe.traceAccess(visitorId, event.event.id) { event.toPublicEvent(share) }
    }

    fun getSettings(): EventParticipationSettings {
        return EventParticipationSettings(settingsService.getValidateRegistrationCode())
    }

    fun requestParticipation(id: String, request: ExternalParticipantAddRequest, lang: String): ExternalParticipantChangeResponse {
        val (share, event) = getEvent(id) ?: return ExternalParticipantChangeResponse.failed()
        logger.info("[${event.event.id}] request participation")
        return participantService.requestParticipation(share, event, request, lang)
    }

    fun changeParticipation(id: String, participantId: String, request: ExternalParticipantChangeRequest): ExternalParticipantChangeResponse {
        val (_, event) = getEvent(id) ?: return ExternalParticipantChangeResponse.failed()
        logger.info("[${event.event.id}] change participation [$participantId]")
        return participantService.changeParticipation(event, participantId, request)
    }

    fun cancelParticipation(id: String, participantId: String): ExternalParticipantChangeResponse {
        val (_, event) = getEvent(id) ?: return ExternalParticipantChangeResponse.failed()
        logger.info("[${event.event.id}] cancel participation [$participantId]")
        return participantService.cancelParticipation(event, participantId)
    }

    fun confirmParticipation(id: String, participantId: String, request: ExternalParticipantConfirmRequest): ExternalParticipantConfirmResponse {
        val (_, event) = getEvent(id) ?: return ExternalParticipantConfirmResponse.failed()
        logger.info("[${event.event.id}] confirm participation [$participantId]")
        return participantService.confirmParticipation(event, participantId, request)
    }

    private fun getEvent(id: String): Pair<Share, EventInfo>? {
        val share = shareService.get(id) ?: return null
        if (!share.enabled) return null
        val event = service.getInfo(share.eventId, null) ?: return null
        if (!event.event.published) return null
        return Pair(share, event)
    }

    fun search(request: PublicEventSearchRequest, key: String, pageable: Pageable): Page<PublicEvent> {
        val link = linkService.findByKey(settingsService.getPublicEventListKey()) ?: return Page.empty()
        if (link.id != key) return Page.empty()
        val systemAccount = accountService.getSystemAccount()
        val response = searchOperator.search(systemAccount, request.convert(), pageable)
        val eventIds = response.result.mapNotNull { it.id.toLongOrNull() }.toSet()

        val shares = shareService.findByEventIds(eventIds).filter { it.enabled }.associateBy { it.eventId }
        val events = service.getInfoByIds(eventIds).filter { it.event.published }

        val result = events.mapNotNull { e -> e.convert(shares[e.event.id]) }

        return Page.of(result, response.result.pageable, response.result.totalSize)
    }

    private fun PublicEventSearchRequest.convert() = EventSearchRequest(fullTextSearch, from, to, false, featured, false, false, onlyAvailableEvents)

    private fun EventInfo.convert(share: Share?): PublicEvent? {
        return if (share != null) this.toPublicEvent(share) else null
    }

    private fun EventInfo.toPublicEvent(share: Share): PublicEvent {
        val entry = EventSearchEntryData.create(this, emptyList())
        return PublicEvent(
            share.id,
            event.start,
            event.finish,
            event.title,
            event.shortText,
            event.longText,
            event.owner.toPublicAccount(),

            event.hasLocation,
            entry.zip ?: "",
            entry.city ?: "",
            entry.country ?: "",

            entry.hasSpaceLeft,
            entry.maxGuestAmount,
            entry.amountAccepted,
            entry.amountOnWaitingList,
            entry.remainingSpace,
            registration?.findTicketLimit(),
            registration?.registration?.ticketsEnabled ?: false,
            registration?.ticketSettings?.waitingList ?: true,
            registration?.ticketSettings?.admissionMinutes,

            entry.categories,
            entry.tags
        )
    }

    fun getPublicEventPreview(id: String): HttpResponse<String> {
        val (share, event) = getEvent(id) ?: return HttpResponse.notFound()
        val shareUrl = settingsService.getShareUrl()
        val portalUrl = settingsService.getPortalUrl()
        val title = Entities.escape(event.event.title)
        val description = Entities.escape(Jsoup.parse(event.event.longText).text())
        val content = """
          <!DOCTYPE html>
          <html>
          <head>
            <meta charset="utf-8">
            <title>$title</title>
            <meta property="og:type" content="website">
            <meta property="og:title" content="$title">
            <meta property="og:description" content="$description">
            <meta property="og:image" content="${portalUrl}/img/banner.png">
            <meta property="og:url" content="${shareUrl}/event/${share.id}">
            <meta name="twitter:card" content="summary">
          </head>
          <body></body>
          </html>
        """.trimIndent()
        return HttpResponse.ok(content).contentType(MediaType.TEXT_HTML)
    }

}