package de.sambalmueslie.openevent.core.module.event.ticket

import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.export.PdfRenderer
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import jakarta.inject.Singleton
import org.apache.velocity.tools.generic.EscapeTool
import java.time.format.DateTimeFormatter
import java.util.Locale

@Singleton
class TicketPdfService(
    private val eventService: EventCrudService,
    private val settingsService: TicketSettingsService,
) {

    companion object {
        const val FILE_NAME = "tickets.pdf"
        private const val TEMPLATE = "templates/ticket-v1.vm"
        private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy · HH:mm 'Uhr'", Locale.GERMAN)
    }

    fun create(registration: Registration, tickets: List<Ticket>, location: Location?): ByteArray? {
        if (tickets.isEmpty()) return null
        val event = eventService.get(registration.eventId) ?: return null
        val pages = tickets.mapIndexed { index, ticket ->
            TicketPdfPage("Ticket ${index + 1} von ${tickets.size}", ticket.name, ticket.place?.format().orEmpty(), ticket.code, PdfRenderer.createQrCode(ticket.token))
        }
        val properties = mapOf(
            "esc" to EscapeTool(),
            "title" to event.title,
            "date" to dateFormatter.format(event.start),
            "admission" to settingsService.getAdmission(registration, event).orEmpty(),
            "place" to location?.format().orEmpty(),
            "tickets" to pages,
        )
        return PdfRenderer.render(PdfRenderer.createContent(TEMPLATE, properties))
    }
}
