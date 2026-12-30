package de.sambalmueslie.openevent.gateway.portal.ticket

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.TicketCheckInService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketPdfService
import de.sambalmueslie.openevent.gateway.portal.registration.redactFor
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketCheckInRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketNameChangeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.gateway.portal.event.EventGuardService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.http.MediaType
import io.micronaut.http.server.types.files.StreamedFile
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class TicketGuardService(
    private val service: TicketService,
    private val checkInService: TicketCheckInService,
    private val settingsService: TicketSettingsService,
    private val pdfService: TicketPdfService,
    private val registrationService: RegistrationCrudService,
    private val eventGuard: EventGuardService,
    private val eventService: EventCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_READ = "registration.read"
        private const val PERMISSION_WRITE = "registration.write"
    }

    private val logger = audit.getLogger("APP Ticket API")

    fun getAll(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_READ) { getScannable(auth, id)?.let { registration -> service.get(registration).map { it.withoutToken() } } }

    fun getOwn(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_READ) { registrationService.get(id)?.let { service.getOwn(it, accountService.find(auth)) } }

    fun getOwnPdf(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_READ) {
            val registration = registrationService.get(id) ?: return@checkPermission null
            val account = accountService.find(auth)
            val location = eventService.getInfo(registration.eventId, account)?.redactFor(account)?.location
            val tickets = service.getOwn(registration, account).filter { it.status == TicketStatus.VALID }
            pdfService.create(registration, tickets, location)?.let { StreamedFile(it.inputStream(), MediaType.APPLICATION_OCTET_STREAM_TYPE).attach(TicketPdfService.FILE_NAME) }
        }

    fun returnTickets(auth: Authentication, id: Long, request: TicketRevokeRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            logger.traceAction(auth, AuditAction.REGISTRATION_TICKET_RETURNED, id.toString(), request) {
                registrationService.returnTickets(accountService.find(auth), id, request)?.map { it.withoutToken() }
            }
        }

    fun getSettings(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_READ) {
            val registration = registrationService.get(id) ?: return@checkPermission null
            eventGuard.getReadable(auth, registration.eventId)?.let { settingsService.get(registration) }
        }

    fun setSettings(auth: Authentication, id: Long, request: TicketSettings) =
        auth.checkPermission(PERMISSION_WRITE) {
            val registration = getOrganized(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_TICKET_SETTINGS_CHANGED, id.toString(), request) { settingsService.set(registration, request) }
        }

    fun setName(auth: Authentication, id: Long, ticketId: Long, request: TicketNameChangeRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (registration, account) = getEditable(auth, id, ticketId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_TICKET_CHANGED, ticketId.toString(), request) { service.setName(registration, ticketId, request)?.withoutToken() }
                ?.let { service.get(registration, ticketId) }?.redactFor(registration, account)
        }

    fun returnTicket(auth: Authentication, id: Long, ticketId: Long) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (_, account) = getEditable(auth, id, ticketId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_TICKET_RETURNED, ticketId.toString()) { registrationService.returnTicket(account, id, ticketId)?.withoutToken() }
        }

    fun revokeTickets(auth: Authentication, id: Long, request: TicketRevokeRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            getOrganized(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_TICKET_RETURNED, id.toString(), request) {
                registrationService.revokeTickets(accountService.find(auth), id, request)?.map { it.withoutToken() }
            }
        }

    fun getAdmission(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_READ) { getScannable(auth, id)?.let { checkInService.getAdmission(it) } }

    fun checkIn(auth: Authentication, id: Long, request: TicketCheckInRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            val registration = getScannable(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_TICKET_CHECKED_IN, id.toString()) {
                checkInService.checkIn(accountService.find(auth), registration, request)?.let { it.copy(ticket = it.ticket?.withoutToken()) }
            }
        }

    fun revertCheckIn(auth: Authentication, id: Long, ticketId: Long) =
        auth.checkPermission(PERMISSION_WRITE) {
            val registration = getScannable(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.REGISTRATION_TICKET_CHECK_IN_REVERTED, ticketId.toString()) {
                checkInService.revert(registration, ticketId)?.withoutToken()
            }
        }

    private fun getScannable(auth: Authentication, id: Long): Registration? {
        val registration = registrationService.get(id) ?: return null
        val event = eventGuard.getReadable(auth, registration.eventId) ?: return null
        if (!checkInService.canScan(event, accountService.find(auth))) throw IllegalAccessException("You are not allowed to scan tickets of that event")
        return registration
    }

    private fun getOrganized(auth: Authentication, id: Long): Registration? {
        val registration = registrationService.get(id) ?: return null
        return eventGuard.getIfAccessible(auth, registration.eventId)?.let { registration }
    }

    private fun getEditable(auth: Authentication, id: Long, ticketId: Long): Pair<Registration, Account>? {
        val registration = registrationService.get(id) ?: return null
        val account = accountService.find(auth)
        val editable = isOwn(registration, account, ticketId) || getOrganized(auth, id) != null
        return if (editable) registration to account else null
    }

    private fun isOwn(registration: Registration, account: Account, ticketId: Long) = service.getOwn(registration, account).any { it.id == ticketId }

    private fun Ticket.redactFor(registration: Registration, account: Account) = if (isOwn(registration, account, id)) this else withoutToken()

    private fun Ticket.withoutToken() = copy(token = "")
}
