package de.sambalmueslie.openevent.core.module.event.participant


import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.config.AppConfig
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.db.EventStorage
import de.sambalmueslie.openevent.core.module.event.location.db.LocationStorage
import de.sambalmueslie.openevent.core.module.event.participant.api.*
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantStorage
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class ParticipantCrudService(
    private val storage: ParticipantStorage,
    private val eventStorage: EventStorage,
    private val locationStorage: LocationStorage,
    private val holdService: ParticipantHoldService,
    private val timeProvider: TimeProvider,
    private val config: AppConfig,
) : BaseCrudService<Long, Participant, ParticipantChangeRequest, ParticipantChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ParticipantCrudService::class.java)
        private const val MAX_NOTE_LENGTH = 1000
    }


    fun get(registration: Registration): List<Participant> {
        return storage.get(registration)
    }

    fun get(registration: List<Registration>): Map<Registration, List<Participant>> {
        return storage.get(registration)
    }

    fun getDetails(registration: Registration): List<ParticipantDetails> {
        return storage.getDetails(registration)
    }

    override fun isValid(request: ParticipantChangeRequest) {
        if (request.size <= 0) throw InvalidRequestException("Size cannot be below zero")
    }

    fun change(
        actor: Account,
        registration: Registration,
        account: Account,
        request: ParticipateRequest,
        status: ParticipantStatus = ParticipantStatus.ACCEPTED,
        waitingListAllowed: Boolean = true,
        confirmation: ParticipantConfirmation? = null,
    ): ParticipateResponse {
        if (request.size <= 0) return remove(actor, registration, account)
        // a participant itself is limited to a reasonable group size, the organizer can add up to the capacity
        validate(request, if (actor.id == account.id) config.maxParticipantSize.toLong() else moderationMaxSize(registration))
        val participant = storage.findByAccount(registration, account)
        if (participant != null) {
            return change(actor, registration, participant, request, waitingListAllowed)
        }
        validateEventAvailableForParticipation(registration)
        val participants = storage.get(registration)

        val placesHeld = confirmation?.placesHeld ?: false
        val availableSpace = if (placesHeld) registration.maxGuestAmount.toLong() else getAvailableSpace(registration)
        val usedSpace = participants.filter { it.status == ParticipantStatus.ACCEPTED && !(placesHeld && it.waitingList) }
            .sumOf { it.size }
        val remainingSpace = availableSpace - usedSpace
        val waitingList = remainingSpace < 0 || request.size > remainingSpace
        if (waitingList && !waitingListAllowed) throw InvalidRequestException("No places left")

        val changeRequest = ParticipantChangeRequest(
            request.size,
            request.note,
            status,
            participants.size,
            waitingList,
            confirmation?.privacyConfirmed ?: timeProvider.now().takeIf { request.privacyConfirmed && actor.id == account.id },
            getTrust(actor, registration, account),
        )

        val result = storage.create(changeRequest, account, registration)
        notifyCreated(actor, result)

        val status: ParticipateStatus = if (waitingList) ParticipateStatus.WAITING_LIST else ParticipateStatus.ACCEPTED
        return getResponse(registration, status, true, result)
    }


    fun issue(actor: Account, registration: Registration, account: Account, amount: Int): ParticipateResponse {
        validateEventAvailableForParticipation(registration)
        val existing = storage.findByAccount(registration, account)
        if (existing?.waitingList == true) throw InvalidRequestException("Contact is on the waiting list")
        val size = amount + (existing?.takeIf { it.status == ParticipantStatus.ACCEPTED }?.size ?: 0L)
        val request = ParticipateRequest(size, existing?.note.orEmpty())
        validate(request, moderationMaxSize(registration))

        val changeRequest = ParticipantChangeRequest(size, request.note, ParticipantStatus.ACCEPTED, existing?.rank ?: storage.get(registration).size, false, trust = getTrust(actor, registration, account))
        if (existing != null) return getResponse(registration, ParticipateStatus.ACCEPTED, false, storage.update(existing.id, changeRequest))
        val result = storage.create(changeRequest, account, registration)
        notifyCreated(actor, result)
        return getResponse(registration, ParticipateStatus.ACCEPTED, true, result)
    }

    fun remove(actor: Account, registration: Registration, account: Account): ParticipateResponse {
        val participants = storage.get(registration)
        val status = ParticipateStatus.DECLINED
        val existing = participants.find { it.author.id == account.id }
            ?: return getResponse(registration, status, false)

        storage.delete(existing.id)
        notifyDeleted(actor, existing)

        val result = updateWaitList(actor, registration)
        return ParticipateResponse(registration, existing, result, status, false)
    }

    fun change(
        actor: Account,
        registration: Registration,
        participantId: Long,
        request: ParticipateRequest,
        waitingListAllowed: Boolean = true,
    ): ParticipateResponse {
        val status = ParticipateStatus.DECLINED
        val participant = findInRegistration(registration, participantId) ?: return getResponse(registration, status, false)
        validate(request, moderationMaxSize(registration))
        return change(actor, registration, participant, request, waitingListAllowed)
    }

    private fun change(
        actor: Account,
        registration: Registration,
        participant: Participant,
        request: ParticipateRequest,
        waitingListAllowed: Boolean,
    ): ParticipateResponse {

        val sizeChanged = participant.size != request.size
        if (!sizeChanged) {
            val result = updateWaitList(actor, registration)
            val status = if (participant.waitingList) ParticipateStatus.WAITING_LIST else ParticipateStatus.ACCEPTED
            return ParticipateResponse(registration, participant, result, status, false)
        }

        var waitingList = true
        var rank = Int.MAX_VALUE

        val participants = storage.get(registration)

        val availableSpace = getAvailableSpace(registration)
        val usedSpace = participants.filter { it.status == ParticipantStatus.ACCEPTED }
            .filter { it.id != participant.id }
            .sumOf { it.size }
        val remainingSpace = availableSpace - usedSpace
        val keepsPlace = !participant.waitingList && request.size < participant.size
        if (keepsPlace || remainingSpace >= request.size) {
            waitingList = false
            rank = participant.rank
        }
        if (waitingList && !participant.waitingList && !waitingListAllowed) throw InvalidRequestException("No places left")

        val status = if (waitingList) ParticipateStatus.WAITING_LIST else ParticipateStatus.ACCEPTED

        val changeRequest = ParticipantChangeRequest(
            request.size,
            request.note,
            ParticipantStatus.ACCEPTED,
            rank,
            waitingList
        )
        val p = storage.update(participant.id, changeRequest)
        val result = updateWaitList(actor, registration)
        return ParticipateResponse(registration, p, result, status, false)
    }

    fun remove(actor: Account, registration: Registration, participantId: Long): ParticipateResponse {
        val status = ParticipateStatus.DECLINED
        val participant = findInRegistration(registration, participantId) ?: return getResponse(registration, status, false)
        storage.delete(participant.id)
        notifyDeleted(actor, participant)

        val result = updateWaitList(actor, registration)
        return ParticipateResponse(registration, participant, result, status, false)
    }

    private fun getAvailableSpace(registration: Registration) = registration.maxGuestAmount - holdService.getHeldPlaces(registration)

    private fun moderationMaxSize(registration: Registration) = maxOf(registration.maxGuestAmount, config.maxParticipantSize).toLong()

    private fun validate(request: ParticipateRequest, maxSize: Long) {
        if (request.size > maxSize) throw InvalidRequestException("Size must not exceed $maxSize")
        if (request.note.length > MAX_NOTE_LENGTH) throw InvalidRequestException("Note is too long")
    }

    /** a participant is only accessible via the registration it belongs to */
    private fun findInRegistration(registration: Registration, participantId: Long): Participant? {
        return storage.get(registration).find { it.id == participantId }
    }

    fun promotePendingWaitlist(actor: Account, registration: Registration): List<Participant> {
        return updateWaitList(actor, registration)
    }

    private fun updateWaitList(actor: Account, registration: Registration): List<Participant> {
        val heldPlaces = holdService.getHeldPlaces(registration)
        var remainingSpace = registration.maxGuestAmount.toLong()

        val acceptedParticipants = storage.get(registration)
            .filter { it.status == ParticipantStatus.ACCEPTED }
            .sortedWith(compareBy({ it.waitingList }, { it.rank }))

        val participantList = mutableListOf<Participant>()
        val waitList = mutableListOf<Participant>()

        acceptedParticipants.forEach { p ->
            val suitable = remainingSpace - (if (p.waitingList) heldPlaces else 0) >= p.size
            if (suitable) {
                remainingSpace -= p.size
                participantList.add(p)
            } else {
                waitList.add(p)
            }
        }

        val participantResult =
            participantList.mapIndexed { index, participant -> updateParticipant(actor, participant, index, false) }
        val waitListResult = waitList.mapIndexed { index, participant ->
            updateParticipant(
                actor,
                participant,
                participantList.size + index,
                true
            )
        }

        return participantResult + waitListResult
    }

    private fun updateParticipant(actor: Account, participant: Participant, rank: Int, waitList: Boolean): Participant {
        val changed = participant.rank != rank || participant.waitingList != waitList
        if (!changed) return participant

        val request = ParticipantChangeRequest(
            participant.size,
            participant.note,
            ParticipantStatus.ACCEPTED,
            rank,
            waitList
        )
        val result = storage.update(participant.id, request)
        notifyUpdated(actor, result)
        return result
    }


    private fun getResponse(
        registration: Registration,
        status: ParticipateStatus,
        created: Boolean,
        participant: Participant? = null,
    ): ParticipateResponse {
        return ParticipateResponse(
            registration,
            participant,
            storage.get(registration),
            status,
            created
        )
    }

    fun deleteByRegistration(actor: Account, registration: Registration) {
        storage.get(registration).forEach {
            storage.delete(it.id)
            notifyDeleted(actor, it)
        }
    }


    fun setTrust(actor: Account, registration: Registration, participantId: Long, trust: ParticipantTrust): Participant? {
        val participant = findInRegistration(registration, participantId) ?: return null
        if (participant.trust == trust) return participant
        return storage.setTrust(participant.id, trust)?.also { notifyUpdated(actor, it) }
    }

    private fun getTrust(actor: Account, registration: Registration, account: Account): ParticipantTrust {
        val event = eventStorage.get(registration.eventId) ?: return ParticipantTrust.OPEN
        if (account.id == event.owner.id || account.confirmed != null) return ParticipantTrust.ACCEPTED
        if (actor.id == event.owner.id) return ParticipantTrust.KNOWN
        if (actor.id != account.id && !actor.serviceAccount) return ParticipantTrust.ACCEPTED
        val location = locationStorage.findByEvent(event)
        return if (location == null || location.publicAddress) ParticipantTrust.ACCEPTED else ParticipantTrust.OPEN
    }

    private fun validateEventAvailableForParticipation(registration: Registration) {
        val event = eventStorage.get(registration.eventId) ?: throw InvalidRequestException("No event with id ${registration.eventId}")
        val status = event.status
        if (status == EventStatus.CANCELED) throw InvalidRequestException("Event ${event.id} not able to modify participation cause canceled")
        if (status == EventStatus.ENDED) throw InvalidRequestException("Event ${event.id} not able to modify participation cause ended")
    }
}
