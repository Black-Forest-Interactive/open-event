package de.sambalmueslie.openevent.core.module.event.participant


import de.sambalmueslie.openevent.common.findByIdOrNull
import de.sambalmueslie.openevent.config.AppConfig
import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.notification.ExternalParticipantNotificationHandler
import de.sambalmueslie.openevent.core.module.event.participant.api.*
import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantData
import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationLockService
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationInfo
import de.sambalmueslie.openevent.core.module.event.share.api.Share
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.common.EmailValidator
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountSetupRequest
import de.sambalmueslie.openevent.core.platform.account.api.ProfileChangeRequest
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import kotlin.concurrent.withLock
import org.slf4j.LoggerFactory
import java.security.SecureRandom
import java.time.Duration
import java.time.format.DateTimeParseException
import java.util.*

@Singleton
class ExternalParticipantService(
    private val accountService: AccountCrudService,
    private val settingsService: SettingsService,
    private val registrationService: RegistrationCrudService,
    private val lockService: RegistrationLockService,
    private val ticketService: TicketService,
    private val notificationHandler: ExternalParticipantNotificationHandler,

    private val repository: ExternalParticipantRepository,
    private val timeProvider: TimeProvider,
    private val config: AppConfig
) {

    companion object {
        private val logger = LoggerFactory.getLogger(ExternalParticipantService::class.java)
        private val phoneRegex = "^[0-9+()/\\-. ]*$".toRegex()
        private val invalidNameChars = "[<>\\p{Cntrl}]".toRegex()
        private const val MAX_NAME_LENGTH = 100
        private const val MAX_PHONE_LENGTH = 50
        internal fun isValidEmail(email: String) = EmailValidator.isValid(email)

        private val RESEND_DELAY: Duration = Duration.ofMinutes(10)
        private val HOLD_DURATION: Duration = Duration.ofMinutes(30)
        private val random = SecureRandom()
    }

    private val expires = try {
        Duration.parse(config.externalParticipantExpires)
    } catch (e: DateTimeParseException) {
        Duration.ofHours(24)
    }
    private val systemAccount = accountService.getSystemAccount()

    fun requestParticipation(share: Share, event: EventInfo, request: ExternalParticipantAddRequest, lang: String): ExternalParticipantChangeResponse {
        val current = event.registration ?: return ExternalParticipantChangeResponse.failed()
        validate(request)
        val limit = current.findTicketLimit()
        if (limit != null && request.size > limit) throw InvalidRequestException("Only $limit tickets per registration")

        // always use the confirmation flow and always answer the same - neither register a known user without
        // confirmation nor reveal whether an email belongs to an account
        val result = lockService.get(current.registration.id).withLock {
            val registration = registrationService.getInfo(current.registration.id) ?: return ExternalParticipantChangeResponse.failed()
            if (registration.registration.ticketsEnabled) validateTickets(event, registration, request)
            updateRequest(event, registration, request, lang).also { releaseUnusedHold(event, registration, request) }
        }
        if (result != null) notificationHandler.handleCreated(systemAccount, share, event, current, result)
        return ExternalParticipantChangeResponse(null, ParticipateStatus.UNCONFIRMED)
    }

    private fun updateRequest(event: EventInfo, registration: RegistrationInfo, request: ExternalParticipantAddRequest, lang: String): ExternalParticipantData? {
        val existing = repository.findByEventIdAndEmail(event.event.id, request.email) ?: return requestParticipationNew(event, registration, request, lang)
        val now = timeProvider.now()
        val expired = existing.isExpired(now)
        val resend = (existing.updated ?: existing.created).plus(RESEND_DELAY).isBefore(now)
        if (!expired && !resend) return null
        if (!expired && !registration.registration.ticketsEnabled) return requestParticipationForExisting(existing)
        repository.delete(existing)
        existing.seatHoldToken?.takeIf { it != request.seatHoldToken }?.let { ticketService.releasePlaces(registration.registration, it) }
        return requestParticipationNew(event, registration, request, lang, existing.takeIf { it.placesHeld && !expired })
    }

    private fun requestParticipationNew(
        event: EventInfo,
        registration: RegistrationInfo,
        request: ExternalParticipantAddRequest,
        lang: String,
        replaced: ExternalParticipantData? = null,
    ): ExternalParticipantData {
        val id = UUID.randomUUID().toString()
        val now = timeProvider.now()
        val ticketsEnabled = registration.registration.ticketsEnabled
        val expiresTimestamp = now.plus(if (ticketsEnabled) HOLD_DURATION else expires)
        val code = (10000 + random.nextInt(90000)).toString()
        val heldPlaces = replaced?.size ?: 0
        val placesHeld = ticketsEnabled && (request.size <= heldPlaces || request.size <= registration.getFreePlaces() + heldPlaces)
        val data = ExternalParticipantData.create(id, event, request, lang.ifBlank { settingsService.getLanguage() }, code, expiresTimestamp, now, placesHeld)
        val result = repository.save(data)
        if (placesHeld || replaced != null) registrationService.promoteWaitlisted(systemAccount, registration.registration)
        return result
    }

    private fun validateTickets(event: EventInfo, registration: RegistrationInfo, request: ExternalParticipantAddRequest) {
        if (event.event.status != EventStatus.ACTIVE) throw InvalidRequestException("Event is not available")
        if (!request.privacyConfirmed) throw InvalidRequestException("Privacy notice needs to be confirmed")
        ticketService.validateNames(request.names, request.size)
        val waitingListAllowed = registration.ticketSettings?.waitingList ?: true
        val available = request.size <= registration.getFreePlaces()
        if (!waitingListAllowed && !available) throw InvalidRequestException("No places left")
        ticketService.claimPlaces(registration.registration, request.seatHoldToken, request.size, available, timeProvider.now().plus(HOLD_DURATION))
    }

    private fun releaseUnusedHold(event: EventInfo, registration: RegistrationInfo, request: ExternalParticipantAddRequest) {
        val token = request.seatHoldToken?.takeIf { registration.registration.ticketsEnabled } ?: return
        if (repository.findByEventIdAndEmail(event.event.id, request.email)?.seatHoldToken != token) ticketService.releasePlaces(registration.registration, token)
    }

    private fun requestParticipationForExisting(existing: ExternalParticipantData): ExternalParticipantData {
        val now = timeProvider.now()
        val expiresTimestamp = now.plus(expires)
        return repository.update(existing.updateExpires(expiresTimestamp, now))
    }


    private fun validate(request: ExternalParticipantAddRequest) {
        if (request.email.isBlank()) throw InvalidRequestException("E-Mail cannot be blank")
        if (request.firstName.isBlank()) throw InvalidRequestException("First name cannot be blank")
        if (request.lastName.isBlank()) throw InvalidRequestException("Last name cannot be blank")
        if (request.size <= 0) throw InvalidRequestException("Size must be a positive number")
        if (request.size > config.maxParticipantSize) throw InvalidRequestException("Size must not exceed ${config.maxParticipantSize}")
        validateName(request.firstName)
        validateName(request.lastName)
        val validEmail = isValidEmail(request.email)
        if (!validEmail) throw InvalidRequestException("Provided E-Mail is invalid")
        validatePhone(request.phone)
        validatePhone(request.mobile)
    }

    private fun validateName(value: String) {
        if (value.length > MAX_NAME_LENGTH || invalidNameChars.containsMatchIn(value)) throw InvalidRequestException("Provided name is invalid")
    }

    private fun validatePhone(value: String) {
        if (value.length > MAX_PHONE_LENGTH || !phoneRegex.matches(value)) throw InvalidRequestException("Provided phone number is invalid")
    }

    fun changeParticipation(event: EventInfo, participantId: String, request: ExternalParticipantChangeRequest): ExternalParticipantChangeResponse {
        // Not yet implemented — return a clean failed response instead of throwing a 500 on this anonymous route.
        logger.warn("changeParticipation is not implemented yet [event=${event.event.id}, participant=$participantId]")
        return ExternalParticipantChangeResponse.failed()
    }

    fun cancelParticipation(event: EventInfo, participantId: String): ExternalParticipantChangeResponse {
        // Not yet implemented — return a clean failed response instead of throwing a 500 on this anonymous route.
        logger.warn("cancelParticipation is not implemented yet [event=${event.event.id}, participant=$participantId]")
        return ExternalParticipantChangeResponse.failed()
    }

    fun confirmParticipation(event: EventInfo, participantId: String, request: ExternalParticipantConfirmRequest): ExternalParticipantConfirmResponse {
        val current = event.registration ?: return ExternalParticipantConfirmResponse.failed()
        return lockService.get(current.registration.id).withLock {
            val registration = registrationService.getInfo(current.registration.id) ?: return ExternalParticipantConfirmResponse.failed()
            val participant = repository.findByIdOrNull(participantId) ?: return ExternalParticipantConfirmResponse.failed()
            val eventValid = participant.eventId == event.event.id
            if (!eventValid) return ExternalParticipantConfirmResponse.failed()
            if (participant.isExpired(timeProvider.now())) return ExternalParticipantConfirmResponse.failed()

            val codeValid = if (settingsService.getValidateRegistrationCode()) request.code == participant.code else true
            if (!codeValid) {
                handleInvalidConfirmation(registration, participant)
            } else {
                handleValidConfirmation(registration, participant)
            }
        }
    }

    private fun handleInvalidConfirmation(registration: RegistrationInfo, participant: ExternalParticipantData): ExternalParticipantConfirmResponse {
        if (participant.invalidConfirmationTrials >= config.maxConfirmationTrials) {
            release(registration, participant)
        } else {
            participant.invalidConfirmationTrials++
            repository.update(participant)
        }
        return ExternalParticipantConfirmResponse.failed()
    }

    private fun handleValidConfirmation(registration: RegistrationInfo, participant: ExternalParticipantData): ExternalParticipantConfirmResponse {
        val (_, account) = getOrCreateAccount(participant) ?: return ExternalParticipantConfirmResponse.failed()
        if (registration.participants.any { it.author.id == account.id }) {
            release(registration, participant)
            return ExternalParticipantConfirmResponse.failed()
        }

        val seatHoldToken = participant.seatHoldToken?.takeIf { ticketService.isPlaceHeld(registration.registration, it) }
        val participateRequest = ParticipateRequest(participant.size, "", names = participant.names, seatHoldToken = seatHoldToken)
        val confirmation = ParticipantConfirmation(participant.privacyConfirmed, participant.placesHeld)
        val participateResponse =
            registrationService.confirmParticipant(systemAccount, registration.registration.id, account, participateRequest, confirmation) ?: return ExternalParticipantConfirmResponse.failed()
        repository.delete(participant)
        if (participant.placesHeld) registrationService.refreshSearch(registration.registration)
        return ExternalParticipantConfirmResponse(participateResponse.participant?.toExternalParticipant(), participateResponse.status)
    }

    private fun release(registration: RegistrationInfo, participant: ExternalParticipantData) {
        repository.delete(participant)
        participant.seatHoldToken?.let { ticketService.releasePlaces(registration.registration, it) }
        if (participant.placesHeld) registrationService.promoteWaitlisted(systemAccount, registration.registration)
    }

    private fun getOrCreateAccount(data: ExternalParticipantData): Pair<Boolean, Account>? {
        val account = accountService.findByEmail(data.email)
        if (account != null) return Pair(false, account)


        val name = "${data.firstName} ${data.lastName}"

        val accountRequest = AccountSetupRequest(
            AccountChangeRequest(name, "", null),
            ProfileChangeRequest(data.email, data.phone, data.mobile, data.firstName, data.lastName, language = data.language),
        )
        val info = accountService.setup(systemAccount, accountRequest)
        val createdAccount = accountService.get(info.id) ?: return null
        return Pair(true, createdAccount)
    }

}