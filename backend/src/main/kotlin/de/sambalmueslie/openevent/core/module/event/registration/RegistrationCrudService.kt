package de.sambalmueslie.openevent.core.module.event.registration


import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.ParticipantConfirmation
import de.sambalmueslie.openevent.core.module.event.participant.ParticipantCrudService
import de.sambalmueslie.openevent.core.module.event.participant.ParticipantHoldService
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantAddRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateResponse
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateStatus
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationChangeRequest
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationDetails
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationInfo
import de.sambalmueslie.openevent.core.module.event.registration.db.RegistrationStorage
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketContact
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountSetupRequest
import de.sambalmueslie.openevent.core.platform.account.api.ProfileChangeRequest
import de.sambalmueslie.openevent.core.platform.search.common.ChangeType
import de.sambalmueslie.openevent.core.platform.search.common.SearchUpdateEvent
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import kotlin.concurrent.withLock
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class RegistrationCrudService(
    private val storage: RegistrationStorage,
    private val participantCrudService: ParticipantCrudService,
    private val accountCrudService: AccountCrudService,
    private val ticketService: TicketService,
    private val ticketSettingsService: TicketSettingsService,
    private val holdService: ParticipantHoldService,
    private val lockService: RegistrationLockService,
) : BaseCrudService<Long, Registration, RegistrationChangeRequest, RegistrationChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(RegistrationCrudService::class.java)
    }

    private var searchListener: RegistrationSearchListener? = null

    fun registerSearch(listener: RegistrationSearchListener) {
        this.searchListener = listener
    }

    fun create(actor: Account, event: Event, request: RegistrationChangeRequest): Registration {
        isValid(request)
        val result = storage.create(request, event)
        request.ticketSettings?.let { ticketSettingsService.set(result, it) }
        notifyCreated(actor, result)
        return result
    }


    override fun isValid(request: RegistrationChangeRequest) {
        if (request.maxGuestAmount <= 0) throw InvalidRequestException("Max guest must be positive number")
        request.ticketSettings?.let { ticketSettingsService.validate(it) }
    }

    fun findByEvent(event: Event): Registration? {
        return storage.findByEvent(event)
    }


    fun validateUpdate(event: Event, request: RegistrationChangeRequest) {
        isValid(request)
        val existing = storage.findByEvent(event) ?: return
        if (request.maxGuestAmount >= existing.maxGuestAmount) return
        val tickets = ticketService.countValid(existing)
        if (request.maxGuestAmount < tickets) throw InvalidRequestException("Max guest must not be lower than the $tickets valid tickets")
    }

    fun updateByEvent(actor: Account, event: Event, request: RegistrationChangeRequest): Registration {
        val existing = storage.findByEvent(event) ?: return create(actor, event, request)
        return lockService.get(existing.id).withLock {
            validateUpdate(event, request)
            val result = storage.update(existing.id, request)
            request.ticketSettings?.let { ticketSettingsService.set(result, it) }
            syncTickets(actor, result)
            notifyUpdated(actor, result)
            result
        }
    }

    fun promoteWaitlisted(actor: Account, registration: Registration) {
        lockService.get(registration.id).withLock {
            participantCrudService.promotePendingWaitlist(actor, registration)
            syncTickets(actor, registration)
        }
        updateSearch(registration, ChangeType.UPDATED)
    }

    fun deleteByEvent(actor: Account, event: Event): Registration? {
        val existing = storage.findByEvent(event) ?: return null
        participantCrudService.deleteByRegistration(actor, existing)
        storage.delete(existing.id)
        notifyDeleted(actor, existing)
        return existing
    }

    fun findByEventIds(eventIds: Set<Long>): List<Registration> {
        return storage.findByEventIds(eventIds)
    }

    fun getParticipants(id: Long): List<Participant> {
        val registration = get(id) ?: return emptyList()
        return participantCrudService.get(registration)
    }

    fun addParticipant(actor: Account, id: Long, account: Account, request: ParticipateRequest): ParticipateResponse? {
        val registration = get(id) ?: return null
        return changeParticipant(actor, registration, account, request)
    }

    fun confirmParticipant(actor: Account, id: Long, account: Account, request: ParticipateRequest, confirmation: ParticipantConfirmation): ParticipateResponse? {
        val registration = get(id) ?: return null
        return changeParticipant(actor, registration, account, request, confirmation)
    }

    fun changeParticipant(
        actor: Account,
        id: Long,
        account: Account,
        request: ParticipateRequest
    ): ParticipateResponse? {
        val registration = get(id) ?: return null
        return changeParticipant(actor, registration, account, request)
    }

    fun removeParticipant(actor: Account, id: Long, account: Account, cancel: ParticipantCancelRequest? = null): ParticipateResponse? {
        val registration = get(id) ?: return null
        return lockService.get(registration.id).withLock {
            validateCancel(actor, registration, account, 0)
            val result = participantCrudService.remove(actor, registration, account)
            syncTickets(actor, registration, result.participant)
            result.participant?.let { p ->
                notify { it.participantRemoved(actor, registration, p, cancel) }
            }
            updateSearch(registration, ChangeType.UPDATED)
            result
        }
    }


    fun addParticipant(actor: Account, id: Long, request: ParticipantAddRequest): ParticipateResponse? {
        val registration = get(id) ?: return null

        val account = createAccount(actor, request) ?: return null
        return changeParticipant(actor, registration, account, ParticipateRequest(request.size,request.note))
    }

    fun issueTickets(actor: Account, id: Long, contact: TicketContact, names: List<String>, holdToken: String): ParticipateResponse? {
        val registration = get(id)?.takeIf { it.ticketsEnabled } ?: return null
        return lockService.get(registration.id).withLock {
            val account = accountCrudService.findByEmail(contact.email)
                ?: createAccount(actor, ParticipantAddRequest(contact.firstName.trim(), contact.lastName.trim(), contact.email, "", "", names.size.toLong(), ""))
                ?: return null
            val result = participantCrudService.issue(actor, registration, account, names.size)
            val existing = (result.participant?.size ?: 0).toInt() - names.size
            processResponse(actor, registration, result, names = List(maxOf(0, existing)) { "" } + names, holdToken = holdToken)
        }
    }

    private fun createAccount(actor: Account, request: ParticipantAddRequest): Account? {
        val profile = ProfileChangeRequest(request.email, request.phone, request.mobile, request.firstName, request.lastName, null, null, null, null, "")
        val info = accountCrudService.setup(actor, AccountSetupRequest(AccountChangeRequest("${request.firstName} ${request.lastName}", "", null), profile))
        return accountCrudService.get(info.id)
    }

    private fun changeParticipant(
        actor: Account,
        registration: Registration,
        account: Account,
        request: ParticipateRequest,
        confirmation: ParticipantConfirmation? = null,
    ): ParticipateResponse {
        return lockService.get(registration.id).withLock {
            validateCancel(actor, registration, account, request.size)
            validateSize(actor, registration, account, request.size)
            validatePrivacy(actor, registration, account, request)
            ticketService.validateNames(request.names, request.size)
            val waitingListAllowed = ticketSettingsService.isWaitingListAllowed(registration)
            claimPlaces(actor, registration, account, request, confirmation)
            val result = participantCrudService.change(actor, registration, account, request, waitingListAllowed = waitingListAllowed, confirmation = confirmation)
            val response = processResponse(actor, registration, result, names = request.names, holdToken = request.seatHoldToken)
            request.seatHoldToken?.let { ticketService.releasePlaces(registration, it) }
            response
        }
    }

    fun changeParticipant(
        actor: Account,
        id: Long,
        participantId: Long,
        request: ParticipateRequest
    ): ParticipateResponse? {
        val registration = get(id) ?: return null
        return lockService.get(registration.id).withLock {
            val result = participantCrudService.change(actor, registration, participantId, request)
            processResponse(actor, registration, result)
        }
    }

    private fun claimPlaces(actor: Account, registration: Registration, account: Account, request: ParticipateRequest, confirmation: ParticipantConfirmation?) {
        if (!registration.ticketsEnabled) return
        val participants = participantCrudService.get(registration)
        val participant = participants.find { it.author.id == account.id }
        val currentSize = participant?.takeUnless { it.waitingList }?.size ?: 0
        if (request.size <= currentSize) return
        val free = registration.maxGuestAmount - holdService.getHeldPlaces(registration) - participants.filter { it.id != participant?.id }.sumOf { it.size }
        val required = currentSize == 0L && actor.id == account.id && confirmation == null && request.size <= free
        ticketService.claimPlaces(registration, request.seatHoldToken, request.size - currentSize, required)
    }

    private fun validateSize(actor: Account, registration: Registration, account: Account, size: Long) {
        if (!registration.ticketsEnabled || actor.id != account.id) return
        val currentSize = participantCrudService.get(registration).find { it.author.id == account.id }?.size ?: 0
        ticketSettingsService.validateSize(registration, size, currentSize)
    }

    private fun validatePrivacy(actor: Account, registration: Registration, account: Account, request: ParticipateRequest) {
        if (!registration.ticketsEnabled || actor.id != account.id || request.size <= 0 || request.privacyConfirmed) return
        val booked = participantCrudService.get(registration).any { it.author.id == account.id }
        if (!booked) throw InvalidRequestException("Privacy notice needs to be confirmed")
    }

    private fun validateCancel(actor: Account, registration: Registration, account: Account, size: Long) {
        if (!registration.ticketsEnabled || actor.id != account.id) return
        val participant = participantCrudService.get(registration).find { it.author.id == account.id } ?: return
        if (participant.waitingList || size >= participant.size) return
        ticketSettingsService.validateCancel(registration)
        if (size < ticketService.countCheckedIn(participant)) throw InvalidRequestException("Ticket is already checked in")
    }

    private fun processResponse(
        actor: Account,
        registration: Registration,
        result: ParticipateResponse,
        returnedTicketIds: Set<Long> = emptySet(),
        names: List<String> = emptyList(),
        holdToken: String? = null,
    ): ParticipateResponse {
        val notified = result.participant?.takeIf { result.status == ParticipateStatus.ACCEPTED }
        syncTickets(actor, registration, result.participant, returnedTicketIds, names, notified, holdToken)
        result.participant?.let { p ->
            if (result.created) {
                notify { it.participantCreated(actor, registration, p, result.status) }
            } else {
                notify { it.participantChanged(actor, registration, p, result.status) }
            }
        }
        updateSearch(registration, ChangeType.UPDATED)
        return result
    }


    fun removeParticipant(actor: Account, id: Long, participantId: Long, cancel: ParticipantCancelRequest? = null): ParticipateResponse? {
        val registration = get(id) ?: return null
        return lockService.get(registration.id).withLock {
            val result = participantCrudService.remove(actor, registration, participantId)
            syncTickets(actor, registration, result.participant)
            result.participant?.let { p ->
                notify { it.participantRemoved(actor, registration, p, cancel) }
            }
            updateSearch(registration, ChangeType.UPDATED)
            result
        }
    }

    fun setTrust(actor: Account, id: Long, participantId: Long, trust: ParticipantTrust): Participant? {
        if (trust == ParticipantTrust.OPEN) throw InvalidRequestException("Trust cannot be reset")
        val registration = get(id) ?: return null
        val existing = getParticipants(id).find { it.id == participantId } ?: return null
        val result = participantCrudService.setTrust(actor, registration, participantId, trust) ?: return null
        if (existing.trust == ParticipantTrust.OPEN) notify { it.participantTrusted(actor, registration, result) }
        return result
    }

    fun returnTicket(actor: Account, id: Long, ticketId: Long): Ticket? {
        val registration = get(id) ?: return null
        return lockService.get(registration.id).withLock {
            val ticket = ticketService.get(registration, ticketId) ?: return null
            validateReturn(ticket)
            val participant = getParticipants(id).find { it.id == ticket.participantId } ?: return null
            if (participant.author.id == actor.id) ticketSettingsService.validateCancel(registration)
            returnTickets(actor, registration, participant, setOf(ticketId))
            ticketService.get(registration, ticketId)
        }
    }

    fun returnTickets(actor: Account, id: Long, request: TicketRevokeRequest): List<Ticket>? {
        val registration = get(id) ?: return null
        return lockService.get(registration.id).withLock {
            val participant = getParticipants(id).find { it.author.id == actor.id } ?: return null
            val tickets = ticketService.getValid(registration, participant.id).filter { it.id in request.ticketIds }
            if (tickets.isEmpty() || tickets.size != request.ticketIds.size) throw InvalidRequestException("Ticket is unknown")
            tickets.forEach { validateReturn(it) }
            ticketSettingsService.validateCancel(registration)
            returnTickets(actor, registration, participant, request.ticketIds)
            ticketService.get(registration).filter { it.id in request.ticketIds }
        }
    }

    private fun syncTickets(
        actor: Account,
        registration: Registration,
        changed: Participant? = null,
        returnedTicketIds: Set<Long> = emptySet(),
        names: List<String> = emptyList(),
        notified: Participant? = null,
        holdToken: String? = null,
    ) {
        val issued = ticketService.sync(actor, registration, changed, returnedTicketIds, names, holdToken)
        if (issued.isEmpty()) return
        participantCrudService.get(registration).filter { it.id in issued && it.id != notified?.id }.forEach { participant ->
            notify { it.ticketsIssued(actor, registration, participant) }
        }
    }

    fun revokeTickets(actor: Account, id: Long, request: TicketRevokeRequest): List<Ticket>? {
        val registration = get(id) ?: return null
        return lockService.get(registration.id).withLock {
            val tickets = ticketService.get(registration).filter { it.id in request.ticketIds }
            if (tickets.isEmpty() || tickets.size != request.ticketIds.size) throw InvalidRequestException("Ticket is unknown")
            tickets.forEach { validateReturn(it) }

            val participants = getParticipants(id).associateBy { it.id }
            tickets.groupBy { participants[it.participantId] }.forEach { (participant, returned) ->
                participant?.let { p -> returnTickets(actor, registration, p, returned.map { it.id }.toSet()) }
            }
            ticketService.get(registration).filter { it.id in request.ticketIds }
        }
    }

    private fun validateReturn(ticket: Ticket) {
        if (ticket.status != TicketStatus.VALID) throw InvalidRequestException("Ticket is not valid anymore")
        if (ticket.checkedIn != null) throw InvalidRequestException("Ticket is already checked in")
    }

    private fun returnTickets(actor: Account, registration: Registration, participant: Participant, ticketIds: Set<Long>) {
        val size = participant.size - ticketIds.size
        if (size <= 0) {
            removeParticipant(actor, registration.id, participant.id)
            return
        }
        val result = participantCrudService.change(actor, registration, participant.id, ParticipateRequest(size, participant.note))
        processResponse(actor, registration, result, ticketIds)
    }

    fun getInfo(id: Long): RegistrationInfo? {
        val registration = get(id) ?: return null
        val participants = participantCrudService.get(registration)
        return RegistrationInfo(registration, participants, ticketSettingsService.get(registration), holdService.getHeldPlaces(registration))
    }

    fun getDetails(id: Long): RegistrationDetails? {
        val registration = get(id) ?: return null
        val participants = participantCrudService.getDetails(registration)
        return RegistrationDetails(registration, participants)
    }


    fun findInfoByEvent(event: Event): RegistrationInfo? {
        val registration = storage.findByEvent(event) ?: return null
        val participants = participantCrudService.get(registration)
        return RegistrationInfo(registration, participants, ticketSettingsService.get(registration), holdService.getHeldPlaces(registration))
    }

    fun findInfosByEventIds(eventIds: Set<Long>): List<RegistrationInfo> {
        val registrations = storage.findByEventIds(eventIds)
        val participants = participantCrudService.get(registrations)
        val heldPlaces = holdService.getHeldPlaces(eventIds)
        return participants.map { RegistrationInfo(it.key, it.value, heldPlaces = heldPlaces[it.key.eventId] ?: 0) }
    }

    fun refreshSearch(registration: Registration) = updateSearch(registration, ChangeType.UPDATED)

    private fun updateSearch(registration: Registration, type: ChangeType) {
        if (this.searchListener == null) return
        this.searchListener?.updateSearch(SearchUpdateEvent(registration, type))
    }

}
