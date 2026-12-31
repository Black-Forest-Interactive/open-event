package de.sambalmueslie.openevent.core.logic.export

import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.export.EventPosterFormat
import de.sambalmueslie.openevent.core.module.event.export.EventPosterService
import de.sambalmueslie.openevent.core.module.event.export.EventSquarePdfExporter
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.export.EventOpenPdfExporter
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.mockk.every
import io.mockk.mockk
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import javax.imageio.ImageIO
import java.time.LocalDateTime

class EventFlyerPdfExportTest {

    private val settingsService = mockk<SettingsService> { every { findByKey(any()) } returns null }
    private val timeProvider = mockk<TimeProvider> { every { now() } returns LocalDateTime.of(2026, 7, 11, 12, 0) }
    private val exporter = EventOpenPdfExporter(settingsService, timeProvider)

    private fun createInfo(): EventInfo {
        val owner = AccountInfo(1, "orga", "", "info@example.com", "Anna", "Beispiel", "de")
        val event = Event(
            1, owner,
            LocalDateTime.of(2026, 8, 1, 14, 0), LocalDateTime.of(2026, 8, 1, 17, 0),
            "Kinderbasteln",
            "<p>Ein betreutes Bastelprogramm für Kinder von 4 bis 10 Jahren. Material ist vorhanden, Eltern können in der Zeit andere Veranstaltungen besuchen.</p>",
            "<ul><li>Färorische Fischsuppe genießen 🎉</li><li>mit Bildern eintauchen</li></ul>",
            "", "", false, true, true, EventStatus.ACTIVE, true, setOf("Sommer"), LocalDateTime.of(2026, 7, 1, 8, 0), null
        )
        val location = Location(1, 1, "Musterweg", "5", "12345", "Musterstadt", "DE", "", 0.0, 0.0, 20)
        val registration = RegistrationInfo(Registration(1, 1, 25, true, false), emptyList())
        return EventInfo(event, location, registration, listOf(Audience(1, "Familien", "")), listOf(Category(1, "Kinder", "")), null, false, false)
    }

    @Test
    fun flyerContainsTitleShortAndLongText() {
        val file = exporter.exportEvent(createInfo())
        assertNotNull(file)

        val (pageCount, text) = Loader.loadPDF(file!!.file).use { it.numberOfPages to PDFTextStripper().getText(it) }
        assertEquals(1, pageCount, "expected a single flyer page")
        assertTrue(text.contains("Kinderbasteln"), "title missing in: $text")
        assertTrue(text.contains("Bastelprogramm"), "short text missing in: $text")
        assertTrue(text.contains("Fischsuppe"), "long text missing in: $text")
        assertTrue(text.contains("Kinder"), "category missing in: $text")
    }

    @Test
    fun posterFormats() {
        val account = mockk<Account>()
        val eventService = mockk<EventCrudService> {
            every { getInfo(1, account) } returns createInfo()
            every { getInfo(2, account) } returns null
        }
        val service = EventPosterService(eventService, exporter, EventSquarePdfExporter(settingsService, timeProvider))

        listOf(EventPosterFormat.A4 to PDRectangle.A4, EventPosterFormat.A5 to PDRectangle.A5).forEach { (format, size) ->
            Loader.loadPDF(service.export(1, account, format)!!.file).use {
                assertEquals(1, it.numberOfPages, "$format")
                assertEquals(size.width, it.getPage(0).mediaBox.width, 1f, "$format")
                assertTrue(PDFTextStripper().getText(it).contains("Kinderbasteln"), "$format")
            }
        }
        val image = ImageIO.read(service.export(1, account, EventPosterFormat.SQUARE)!!.file)
        assertEquals(1080 to 1080, image.width to image.height)
        assertNull(service.export(2, account, EventPosterFormat.SQUARE))
    }
}
