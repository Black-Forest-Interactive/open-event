package de.sambalmueslie.openevent.core.logic.export

import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.link.LinkCrudService
import de.sambalmueslie.openevent.core.base.link.api.Link
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.export.EventNoticePdfExporter
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationInfo
import de.sambalmueslie.openevent.core.module.event.share.api.Share
import de.sambalmueslie.openevent.core.module.event.share.api.ShareInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.mockk.every
import io.mockk.mockk
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class EventNoticePdfExportTest {

    @Test
    fun noticeContainsTitleAndShortText() {
        val settingsService = mockk<SettingsService>()
        every { settingsService.findByKey(any()) } returns null
        every { settingsService.getPublicEventListKey() } returns "public-list"
        every { settingsService.getShareUrl() } returns "https://example.com"
        val linkService = mockk<LinkCrudService>()
        every { linkService.findByKey("public-list") } returns
                Link("l1", "public-list", true, emptyMap(), LocalDateTime.of(2026, 7, 1, 8, 0), null)
        val timeProvider = mockk<TimeProvider>()
        every { timeProvider.now() } returns LocalDateTime.of(2026, 7, 11, 12, 0)

        val exporter = EventNoticePdfExporter(settingsService, linkService, timeProvider)

        val owner = AccountInfo(1, "orga", "", "info@example.com", "Anna", "Beispiel", "de")
        val event = Event(
            1, owner,
            LocalDateTime.of(2026, 8, 1, 14, 0), LocalDateTime.of(2026, 8, 1, 17, 0),
            "Kinderbasteln",
            "<p>Ein betreutes Bastelprogramm für Kinder von 4 bis 10 Jahren.</p>",
            "Langer Text",
            "", "", false, true, true, EventStatus.ACTIVE, true, emptySet(), LocalDateTime.of(2026, 7, 1, 8, 0), null
        )
        val location = Location(1, 1, "Musterweg", "5", "12345", "Musterstadt", "DE", "", 0.0, 0.0, 20)
        val registration = RegistrationInfo(Registration(1, 1, 25, true, false), emptyList())
        val share = ShareInfo(Share("abc", 1, true, LocalDateTime.of(2026, 7, 1, 8, 0), null), "https://example.com/share/abc")
        val info = EventInfo(event, location, registration, emptyList(), listOf(Category(1, "Kinder", "")), share, false, false)

        val file = exporter.exportEvents { sequenceOf(info) }
        assertNotNull(file)

        val text = Loader.loadPDF(file!!.file).use { PDFTextStripper().getText(it) }
        assertTrue(text.contains("Kinderbasteln"), "title missing in: $text")
        assertTrue(text.contains("Bastelprogramm"), "short text missing in: $text")
    }
}
