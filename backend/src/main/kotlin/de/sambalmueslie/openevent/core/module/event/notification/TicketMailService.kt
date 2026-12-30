package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.TicketPdfService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.cancel.TicketCancelService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.infrastructure.mail.api.Attachment
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class TicketMailService(
    private val service: NotificationService,
    private val ticketService: TicketService,
    private val settingsService: TicketSettingsService,
    private val pdfService: TicketPdfService,
    private val cancelService: TicketCancelService,
) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(TicketMailService::class.java)
        const val KEY_PARTICIPANT_TICKETS = "registration.participant.tickets"
    }

    fun send(actor: Account, event: Event, location: Location, registration: Registration, participant: Participant): Boolean {
        if (!registration.ticketsEnabled) return false
        return try {
            val tickets = ticketService.getValid(registration, participant.id)
            val pdf = pdfService.create(registration, tickets, location) ?: return false
            val admission = settingsService.getAdmission(registration, event).orEmpty()
            val content = TicketContent(event, participant, location, tickets.size, admission, cancelService.createLink(registration, participant).orEmpty(), getPlaces(tickets))
            val attachments = listOf(Attachment(TicketPdfService.FILE_NAME, pdf, "application/pdf"), EventCalendarAttachment.create(event, location))
            service.processPersonal(NotificationEvent(KEY_PARTICIPANT_TICKETS, actor, content, attachments = attachments), participant.author)
        } catch (e: Exception) {
            logger.error("Cannot send tickets of participant ${participant.id}", e)
            false
        }
    }

    private fun getPlaces(tickets: List<Ticket>): String {
        return tickets.mapNotNull { it.place?.format() }.groupingBy { it }.eachCount()
            .map { (place, amount) -> if (amount > 1) "$amount × $place" else place }
            .joinToString("; ")
    }
}
