package de.sambalmueslie.openevent.core.module.event.search

import com.jillesvangurp.ktsearch.*
import com.jillesvangurp.ktsearch.SearchResponse
import de.sambalmueslie.openevent.config.OpenSearchConfig
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.db.EventBookmarkRelation
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.search.api.DateHistogramEntry
import de.sambalmueslie.openevent.core.module.event.search.api.EventCreatedSearchRequest
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchEntry
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchResponse
import de.sambalmueslie.openevent.core.module.event.search.api.OwnParticipation
import de.sambalmueslie.openevent.core.module.event.search.api.OwnParticipationStatus
import de.sambalmueslie.openevent.core.module.event.search.api.StatusAggregationEntry
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.db.AccountStorageService
import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest
import de.sambalmueslie.openevent.core.platform.search.common.BaseOpenSearchOperator
import de.sambalmueslie.openevent.core.platform.search.common.ChangeType
import de.sambalmueslie.openevent.core.platform.search.common.SearchClientFactory
import de.sambalmueslie.openevent.core.platform.search.common.SearchUpdateEvent
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Singleton
open class EventSearchOperator(
    private val service: EventCrudService,
    private val registrationService: RegistrationCrudService,
    private val accountService: AccountStorageService,
    private val ticketService: TicketService,

    private val fieldMapping: EventFieldMappingProvider,
    private val queryBuilder: EventSearchQueryBuilder,
    private val createdQueryBuilder: EventCreatedSearchQueryBuilder,
    config: OpenSearchConfig,
    openSearch: SearchClientFactory,
) : BaseOpenSearchOperator<EventSearchEntry, EventSearchRequest, EventSearchResponse>(openSearch, "event", config, logger) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(EventSearchOperator::class.java)
    }

    init {
        service.registerSearch { evt -> handleEventInfoChanged(evt) }
        registrationService.registerSearch { evt -> handleRegistrationChanged(evt) }
    }

    override fun getFieldMappingProvider() = fieldMapping
    override fun getSearchQueryBuilder() = queryBuilder

    override fun initialLoadPage(pageable: Pageable): Page<Pair<String, String>> {
        val page = service.getInfos(pageable)
        val bookmarks = service.getBookmarks(page.content.map { it.event.id }.toSet()).groupBy { it.eventId }
        return page.map { convert(it, bookmarks[it.event.id] ?: emptyList()) }
    }

    private fun convert(obj: EventInfo, bookmarks: List<EventBookmarkRelation>): Pair<String, String> {
        val input = EventSearchEntryData.create(obj, bookmarks)
        return Pair(input.id, mapper.writeValueAsString(input))
    }

    private fun handleEventInfoChanged(event: SearchUpdateEvent<EventInfo>) {
        if (event.type == ChangeType.DELETED) {
            deleteDocument(event.data.event.id.toString())
        } else {
            val bookmarks = service.getBookmarks(event.data.event.id)
            val data = convert(event.data, bookmarks)
            updateDocument(data)
        }
    }

    private fun handleRegistrationChanged(event: SearchUpdateEvent<Registration>) {
        val info = service.getInfo(event.data.eventId, null) ?: return
        handleEventInfoChanged(SearchUpdateEvent(info, event.type))
    }

    override fun processSearchResponse(
        actor: Account,
        request: SearchRequest,
        response: SearchResponse,
        pageable: Pageable
    ): EventSearchResponse {
        val data = response.hits?.hits?.map {
            it.parseHit<EventSearchEntryData>()
        } ?: emptyList()

        val dateHistogram = response.aggregations.dateHistogramResult(EventSearchEntryData::date.name).buckets
            .map { it.parse<DateHistogramBucket>() }
            .map { DateHistogramEntry(LocalDate.parse(it.keyAsString, DateTimeFormatter.ISO_DATE_TIME), it.docCount) }

        val statusAggregation = response.aggregations.termsResult("status").buckets
            .map { it.parse<TermsBucket>() }
            .map { StatusAggregationEntry(EventStatus.valueOf(it.key), it.docCount) }

        val ownEventIds = data.filter { actor.id in it.participant }.map { it.id.toLong() }.toSet()
        val ownTickets = ticketService.countOwn(actor, ownEventIds)
        val ownParticipations = getOwnParticipations(actor, ownEventIds)
        val content = data.mapNotNull {
            val owner = accountService.getInfo(it.owner) ?: return@mapNotNull null
            it.convert(actor, owner, ownTickets[it.id.toLong()] ?: 0, ownParticipations[it.id.toLong()])
        }

        return EventSearchResponse(Page.of(content, pageable, response.total), dateHistogram, statusAggregation)
    }

    private fun getOwnParticipations(actor: Account, eventIds: Set<Long>): Map<Long, OwnParticipation> {
        if (eventIds.isEmpty()) return emptyMap()
        return registrationService.findInfosByEventIds(eventIds).mapNotNull { info ->
            info.participants.find { it.author.id == actor.id }?.let { info.registration.eventId to OwnParticipation(info.registration.id, getStatus(it)) }
        }.toMap()
    }

    private fun getStatus(participant: Participant) = when {
        participant.waitingList -> OwnParticipationStatus.WAITING_LIST
        participant.trust == ParticipantTrust.OPEN -> OwnParticipationStatus.REQUESTED
        else -> OwnParticipationStatus.CONFIRMED
    }


    fun searchCreated(actor: Account, request: EventCreatedSearchRequest, pageable: Pageable): EventSearchResponse {
        val response = runBlocking {
            client.search(key(), block = createdQueryBuilder.buildSearchQuery(pageable, request, actor))
        }
        return processSearchResponse(actor, request, response, pageable)
    }

}