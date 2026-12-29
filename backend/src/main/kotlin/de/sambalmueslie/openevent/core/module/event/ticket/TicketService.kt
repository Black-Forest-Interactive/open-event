package de.sambalmueslie.openevent.core.module.event.ticket

import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantStatus
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantStorage
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketNameChangeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import de.sambalmueslie.openevent.core.module.event.ticket.db.TicketData
import de.sambalmueslie.openevent.core.module.event.ticket.db.TicketRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.security.SecureRandom
import java.time.LocalDateTime
import java.util.Base64

@Singleton
open class TicketService(
    private val repository: TicketRepository,
    private val participantStorage: ParticipantStorage,
    private val placeHandlers: List<TicketPlaceHandler>,
    private val placeService: TicketPlaceService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val TOKEN_BYTES = 32
        private const val MAX_TEXT_LENGTH = 255
        private val invalidTextChars = "[<>\\p{Cntrl}]".toRegex()
        private val random = SecureRandom()
        private val encoder = Base64.getUrlEncoder().withoutPadding()

        internal fun isValidText(text: String) = text.length <= MAX_TEXT_LENGTH && !invalidTextChars.containsMatchIn(text)
    }

    open fun get(registration: Registration): List<Ticket> {
        return placeService.addPlaces(registration.eventId, repository.findByRegistrationIdOrderByNumber(registration.id).map { it.convert(registration.eventId) })
    }

    open fun get(registration: Registration, id: Long): Ticket? {
        return repository.findByIdAndRegistrationId(id, registration.id)?.let { placeService.addPlace(registration.eventId, it.convert(registration.eventId)) }
    }

    open fun countValid(registration: Registration): Long {
        return repository.countByRegistrationIdAndStatus(registration.id, TicketStatus.VALID)
    }

    open fun countCheckedIn(participant: Participant): Long {
        return repository.countByParticipantIdAndStatusAndCheckedInIsNotNull(participant.id, TicketStatus.VALID)
    }

    open fun getOwn(registration: Registration, account: Account): List<Ticket> {
        val participant = participantStorage.findByAccount(registration, account) ?: return emptyList()
        return get(registration).filter { it.participantId == participant.id }
    }

    open fun countOwn(account: Account, eventIds: Set<Long>): Map<Long, Int> {
        if (eventIds.isEmpty()) return emptyMap()
        return repository.findEventIdsOfOwnTickets(account.id, eventIds).groupingBy { it }.eachCount()
    }

    open fun getValid(registration: Registration, participantId: Long): List<Ticket> {
        return get(registration).filter { it.participantId == participantId && it.status == TicketStatus.VALID }
    }

    open fun claimPlaces(registration: Registration, holdToken: String?, amount: Long, required: Boolean, until: LocalDateTime? = null) {
        placeHandlers.forEach { it.claim(registration, holdToken, amount, required, until) }
    }

    open fun isPlaceHeld(registration: Registration, holdToken: String): Boolean {
        return placeHandlers.any { it.isHeld(registration, holdToken) }
    }

    open fun releasePlaces(registration: Registration, holdToken: String) {
        placeHandlers.forEach { it.release(registration, holdToken) }
    }

    open fun validateNames(names: List<String>, size: Long) {
        if (names.size > size) throw InvalidRequestException("More names than tickets")
        names.forEach { validateName(it.trim()) }
    }

    @Transactional
    open fun setName(registration: Registration, id: Long, request: TicketNameChangeRequest): Ticket? {
        val name = request.name.trim()
        if (name.isEmpty()) throw InvalidRequestException("Provided name is invalid")
        validateName(name)
        repository.lockRegistration(registration.id) ?: return null
        val ticket = repository.findByIdAndRegistrationId(id, registration.id) ?: return null
        if (ticket.status != TicketStatus.VALID) throw InvalidRequestException("Ticket is not valid anymore")
        return repository.update(ticket.update(name, timeProvider.now())).convert(registration.eventId)
    }

    @Transactional
    open fun sync(actor: Account, registration: Registration, changed: Participant? = null, returnedIds: Set<Long> = emptySet(), names: List<String> = emptyList(), holdToken: String? = null): Set<Long> {
        if (!registration.ticketsEnabled && !repository.existsByRegistrationId(registration.id)) return emptySet()
        repository.lockRegistration(registration.id) ?: return emptySet()

        val participants = participantStorage.get(registration).sortedBy { it.rank }
        val tickets = repository.findByRegistrationIdAndStatusOrderByNumber(registration.id, TicketStatus.VALID).groupBy { it.participantId }

        val participantIds = participants.map { it.id }.toSet()
        tickets.filterKeys { it !in participantIds }.values.flatten().let { cancel(actor, it, changed) }

        var number = repository.findMaxNumberByRegistrationId(registration.id) ?: 0
        val issued = mutableMapOf<Long, List<Ticket>>()
        participants.forEach { participant ->
            val existing = tickets[participant.id] ?: emptyList()
            val amount = getAmount(participant)
            existing.sortedWith(compareBy({ it.id in returnedIds }, { it.checkedIn == null })).drop(amount).let { cancel(actor, it, participant) }
            if (registration.ticketsEnabled) {
                val requested = if (participant.id == changed?.id) names else emptyList()
                val created = (existing.size until amount).map { index ->
                    create(registration, participant, ++number, index, requested.getOrNull(index).orEmpty().trim())
                }
                if (created.isNotEmpty()) issued[participant.id] = created
            }
        }
        issued.entries.sortedByDescending { it.key == changed?.id }.forEach { (id, created) ->
            placeHandlers.forEach { it.issued(registration, created, holdToken.takeIf { id == changed?.id }) }
        }
        return issued.keys
    }

    private fun validateName(name: String) {
        if (!isValidText(name)) throw InvalidRequestException("Provided name is invalid")
    }

    private fun getAmount(participant: Participant): Int {
        val hasPlace = participant.status == ParticipantStatus.ACCEPTED && !participant.waitingList
        return if (hasPlace) participant.size.toInt() else 0
    }

    private fun create(registration: Registration, participant: Participant, number: Int, index: Int, requested: String): Ticket {
        val token = encoder.encodeToString(ByteArray(TOKEN_BYTES).also { random.nextBytes(it) })
        val name = requested.ifEmpty { if (index == 0) participant.author.getTitle() else "" }
        return repository.save(TicketData(0, registration.id, participant.id, number, token, name, TicketStatus.VALID, created = timeProvider.now())).convert(registration.eventId)
    }

    private fun cancel(actor: Account, tickets: List<TicketData>, participant: Participant?) {
        if (tickets.isEmpty()) return
        val status = if (participant?.author?.id == actor.id) TicketStatus.CANCELED else TicketStatus.REVOKED
        tickets.forEach { repository.update(it.update(status, timeProvider.now())) }
        placeHandlers.forEach { handler -> handler.returned(tickets.map { it.id }.toSet()) }
    }
}
