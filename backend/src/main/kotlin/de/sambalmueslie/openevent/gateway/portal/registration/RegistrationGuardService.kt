package de.sambalmueslie.openevent.gateway.portal.registration

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantAddRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateResponse
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationDetails
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.portal.event.EventGuardService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class RegistrationGuardService(
    private val service: RegistrationCrudService,
    private val eventService: EventGuardService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_READ = "registration.read"
        private const val PERMISSION_WRITE = "registration.write"
    }

    private val logger = audit.getLogger("APP Registration API")

    fun getParticipants(auth: Authentication, id: Long): List<Participant> {
        return auth.checkPermission(PERMISSION_READ) {
            val registration = service.get(id) ?: return@checkPermission emptyList()
            eventService.getIfAccessible(auth, registration.eventId) ?: return@checkPermission emptyList()
            service.getParticipants(id)
        }
    }

    fun addParticipant(auth: Authentication, id: Long, request: ParticipateRequest): ParticipateResponse? {
        return auth.checkPermission(PERMISSION_WRITE) {
            val account = accountService.get(auth) ?: throw InvalidRequestException("Cannot find account")
            val registration = service.get(id) ?: return@checkPermission null
            eventService.getReadable(auth, registration.eventId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_PARTICIPANT_ADDED, id.toString(), request) {
                service.addParticipant(account, id, account, request)?.redactFor(account)
            }
        }
    }

    fun changeParticipant(auth: Authentication, id: Long, request: ParticipateRequest): ParticipateResponse? {
        return auth.checkPermission(PERMISSION_WRITE) {
            val account = accountService.get(auth) ?: throw InvalidRequestException("Cannot find account")
            logger.traceAction(auth, AuditAction.REGISTRATION_PARTICIPANT_CHANGED, id.toString(), request) {
                service.changeParticipant(account, id, account, request)?.redactFor(account)
            }
        }
    }

    fun removeParticipant(auth: Authentication, id: Long): ParticipateResponse? {
        return auth.checkPermission(PERMISSION_WRITE) {
            val account = accountService.get(auth) ?: throw InvalidRequestException("Cannot find account")
            logger.traceAction(auth, AuditAction.REGISTRATION_PARTICIPANT_REMOVED, id.toString(), "") {
                service.removeParticipant(account, id, account)?.redactFor(account)
            }
        }
    }

    fun cancelParticipant(auth: Authentication, id: Long, request: ParticipantCancelRequest): ParticipateResponse? =
        auth.checkPermission(PERMISSION_WRITE) {
            validate(request)
            val account = accountService.get(auth) ?: throw InvalidRequestException("Cannot find account")
            logger.traceAction(auth, AuditAction.REGISTRATION_PARTICIPANT_REMOVED, id.toString(), "") {
                service.removeParticipant(account, id, account, request.copy(notify = true))?.redactFor(account)
            }
        }

    fun moderationParticipateManual(auth: Authentication, id: Long, request: ParticipantAddRequest): ParticipateResponse? {
        return auth.checkPermission(PERMISSION_WRITE) {
            val (registration, _, actor) = getIfAccessible(auth, id) ?: return@checkPermission null
            val account = accountService.findByEmail(request.email)
            logger.traceAction(auth, AuditAction.REGISTRATION_PARTICIPANT_ADDED, id.toString(), request) {
                if (account != null) {
                    service.addParticipant(actor, registration.id, account, ParticipateRequest(request.size, request.note))
                } else {
                    service.addParticipant(actor, registration.id, request)
                }
            }
        }
    }

    fun moderationChangeParticipant(auth: Authentication, id: Long, participantId: Long, request: ParticipateRequest): ParticipateResponse? {
        return auth.checkPermission(PERMISSION_WRITE) {
            val (registration, _, actor) = getIfAccessible(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_PARTICIPANT_CHANGED, participantId.toString(), request) {
                service.changeParticipant(actor, registration.id, participantId, request)
            }
        }
    }

    fun setTrust(auth: Authentication, id: Long, participantId: Long, value: ParticipantTrust): Participant? =
        auth.checkPermission(PERMISSION_WRITE) {
            val (registration, _, actor) = getIfAccessible(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_PARTICIPANT_TRUSTED, participantId.toString(), value) {
                service.setTrust(actor, registration.id, participantId, value)
            }
        }

    fun moderationRemoveParticipant(auth: Authentication, id: Long, participantId: Long, request: ParticipantCancelRequest = ParticipantCancelRequest()): ParticipateResponse? {
        return auth.checkPermission(PERMISSION_WRITE) {
            validate(request)
            val (registration, _, actor) = getIfAccessible(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_PARTICIPANT_REMOVED, participantId.toString()) {
                service.removeParticipant(actor, registration.id, participantId, request)
            }
        }
    }

    private fun validate(request: ParticipantCancelRequest) {
        if (request.message.length > ParticipantCancelRequest.MAX_MESSAGE_LENGTH) throw InvalidRequestException("Message too long")
    }

    fun getDetails(auth: Authentication, id: Long): RegistrationDetails? {
        return auth.checkPermission(PERMISSION_READ) {
            val (registration, _, _) = getIfAccessible(auth, id) ?: return@checkPermission null
            service.getDetails(registration.id)
        }
    }

    fun getIfAccessible(auth: Authentication, id: Long): Triple<Registration, Event, Account>? {
        val registration = service.get(id) ?: return null
        val (event, account) = eventService.getIfAccessible(auth, registration.eventId) ?: return null
        return Triple(registration, event, account)
    }
}