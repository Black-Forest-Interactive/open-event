package de.sambalmueslie.openevent.core.module.event.participant

import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.TicketPlaceHandler
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton

@Singleton
class ParticipantHoldService(
    private val repository: ExternalParticipantRepository,
    private val placeHandlers: List<TicketPlaceHandler>,
    private val timeProvider: TimeProvider,
) {

    fun getHeldPlaces(registration: Registration): Long = getHeldPlaces(setOf(registration.eventId))[registration.eventId] ?: 0

    fun getHeldPlaces(eventIds: Set<Long>): Map<Long, Long> {
        if (eventIds.isEmpty()) return emptyMap()
        val held = repository.findByEventIdInListAndPlacesHeldTrueAndExpiresGreaterThan(eventIds, timeProvider.now())
            .groupBy { it.eventId }
            .mapValues { (_, holds) -> holds.sumOf { it.size } }
        return placeHandlers.fold(held) { result, handler ->
            val reserved = handler.getReservedPlaces(eventIds)
            (result.keys + reserved.keys).associateWith { (result[it] ?: 0) + (reserved[it] ?: 0) }
        }
    }
}
