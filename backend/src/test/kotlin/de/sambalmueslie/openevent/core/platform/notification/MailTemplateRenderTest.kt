package de.sambalmueslie.openevent.core.platform.notification

import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentReminder
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.contact.EventContact
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.notification.EventReminderContent
import de.sambalmueslie.openevent.core.module.event.notification.ParticipantReviewContent
import de.sambalmueslie.openevent.core.module.event.notification.RegistrationEventContent
import de.sambalmueslie.openevent.core.module.event.notification.TicketContent
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantStatus
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.appointment.notification.GroupAppointmentContent
import de.sambalmueslie.openevent.core.module.group.booking.notification.RoomBookingContent
import de.sambalmueslie.openevent.core.module.group.notification.GroupMemberContent
import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.module.notice.api.NoticeCategory
import de.sambalmueslie.openevent.core.module.notice.api.NoticeKind
import de.sambalmueslie.openevent.core.module.notice.api.NoticePriceType
import de.sambalmueslie.openevent.core.module.notice.api.NoticeStatus
import de.sambalmueslie.openevent.core.module.notice.notification.NoticeContent
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.worship.kids.notification.KidsAssignmentContent
import de.sambalmueslie.openevent.core.module.worship.kids.notification.KidsAssignmentContentEntry
import de.sambalmueslie.openevent.core.module.worship.kids.notification.KidsPollContent
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTemplate
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.time.LocalDateTime

/**
 * Renders the mail templates from the repository's `templates/` directory to make sure the velocity syntax is valid.
 */
class MailTemplateRenderTest {

    private val renderer = TemplateRenderer()
    private val now = LocalDateTime.of(2026, 3, 10, 18, 0)
    private val owner = AccountInfo(1, "owner", "", "owner@test.de", "Olaf", "Owner", "de")
    private val author = AccountInfo(2, "user", "", "user@test.de", "Paula", "Participant", "de")
    private val event = Event(1, owner, now, now.plusHours(2), "Sommerfest", "", "", "", "", false, true, true, EventStatus.ACTIVE, true, emptySet(), now, null)
    private val registration = Registration(1, 1, 10, false, false)
    private val participant = Participant(1, 2, "", ParticipantStatus.ACCEPTED, 0, false, author, now)
    private val location = Location(1, 1, "Hauptstraße", "1", "12345", "Musterstadt", "DE", "", 0.0, 0.0, 0)

    /** the mail templates live outside of the repository (ignored), so these tests only run where they are available */
    private fun render(file: String, content: Any): String {
        val source = File("../templates/$file")
        assumeTrue(source.exists(), "mail template $file not available")
        return renderHtml(source.readText(), content)
    }

    private fun renderHtml(html: String, content: Any): String {
        val template = NotificationTemplate(1, "subject", "de", html, false)
        return renderer.render(NotificationEvent("test", mockk<Account>(relaxed = true), content), template).htmlText!!
    }

    @Test
    fun memberAddedMailNamesGroupAndSender() {
        val group = mockk<Group> { every { title } returns "Hausmeister <b>" }
        val html = render("group.member.added.html", GroupMemberContent(group, "Mona Muster", "", "https://test/portal"))
        listOf("Mona Muster hat dich", "Hausmeister &lt;b&gt;", "https://test/portal").forEach { assertTrue(html.contains(it), it) }
        assertFalse(html.contains("$"))
    }

    @Test
    fun reminderContainsContactAndLocation() {
        val html = render("event.reminder.html", EventReminderContent(event, registration, participant, location, EventContact(1, "0761 1234", "")))
        assertTrue(html.contains("Sommerfest"))
        assertTrue(html.contains("Hauptstraße 1, 12345 Musterstadt"))
        assertTrue(html.contains("tel:0761 1234"))
        assertFalse(html.contains(">Handy<"))
        assertFalse(html.contains("\$content"))
    }

    @Test
    fun reminderWithoutLocationAndContact() {
        val html = render("event.reminder.html", EventReminderContent(event, registration, participant, null, null))
        assertFalse(html.contains(">Addresse<"))
        assertFalse(html.contains(">Telefon<"))
        assertFalse(html.contains("\$content"))
    }

    @Test
    fun removedContainsEscapedCancelMessage() {
        val cancel = ParticipantCancelRequest("Leider krank <b>sorry</b>\nBis bald")
        val html = render("registration.participant.removed.html", RegistrationEventContent(event, registration, participant, location, cancel))
        assertTrue(html.contains("Leider krank &lt;b&gt;sorry&lt;/b&gt;<br>Bis bald"))
    }

    @Test
    fun declinedNamesTheReasonOfTheHost() {
        val content = RegistrationEventContent(event, registration, participant, location, ParticipantCancelRequest("Leider voll <b>"), true)
        val removed = render("registration.participant.declined.html", content)
        assertTrue(removed.contains("vom Veranstalter entfernt") && removed.contains("Grund: Leider voll &lt;b&gt;"))
        assertFalse(render("registration.participant.declined.html", content.copy(cancel = null)).contains("Grund:"))
        val own = render("registration.participant.declined.html", content.copy(removedByHost = false))
        assertTrue(own.contains("deine Absage zu Sommerfest wurde registriert") && !own.contains("Leider voll"))
        listOf(removed, own).forEach { assertFalse(it.contains("\$content") || it.contains("#if") || it.contains("#else") || it.contains("#end")) }
    }

    @Test
    fun removedWithoutCancelMessage() {
        val html = render("registration.participant.removed.html", RegistrationEventContent(event, registration, participant, location))
        assertFalse(html.contains(">Nachricht<"))
    }

    @Test
    fun ticketMailContainsCancelLink() {
        val content = TicketContent(event, participant, location, 2, "17:30 Uhr", "https://test/ticket/abc", "Mitte C4; Mitte C5")
        val html = render("registration.participant.tickets.html", content)
        listOf("href=\"https://test/ticket/abc\"", "17:30 Uhr", "Mitte C4; Mitte C5", "Sommerfest", "Hauptstraße 1, 12345 Musterstadt").forEach { assertTrue(html.contains(it), it) }
        val plain = render("registration.participant.tickets.html", content.copy(admission = "", cancelLink = "", places = ""))
        assertFalse(plain.contains("ohne Anmeldung") || plain.contains("Einlass ab") || plain.contains(">Platz<"))
        listOf(html, plain).forEach { assertFalse(it.contains("\$content") || it.contains("\${") || it.contains("#if") || it.contains("#end")) }
    }

    @Test
    fun hiddenAddressIsExplained() {
        val hidden = location.hideAddress()
        val mails = listOf(
            render("registration.participant.accepted.html", RegistrationEventContent(event, registration, participant, hidden)),
            render("registration.participant.tickets.html", TicketContent(event, participant, hidden, 2, "", "")),
            render("event.reminder.html", EventReminderContent(event, registration, participant, hidden, null)),
        )
        mails.forEach { assertTrue(it.contains(">12345 Musterstadt<br>Die genaue Adresse") && !it.contains("Hauptstraße") && !it.contains("#end")) }
        assertFalse(render("registration.participant.accepted.html", RegistrationEventContent(event, registration, participant, location)).contains("Die genaue Adresse"))
        listOf("registration.participant.accepted.html", "registration.participant.waitlist.html").forEach {
            assertTrue(render(it, RegistrationEventContent(event, registration, participant, location, changeLink = "https://share/ticket/abc")).contains("href=\"https://share/ticket/abc\""))
            assertFalse(render(it, RegistrationEventContent(event, registration, participant, location)).contains("/ticket/"))
        }
    }

    @Test
    fun reviewMailContainsAllAnswers() {
        val html = render("registration.participant.review.html", ParticipantReviewContent(event, participant, "https://test/participant/abc"))
        assertEquals(listOf("KNOWN", "ACCEPTED", "REJECTED"), Regex("href=\"https://test/participant/abc\\?answer=(\\w+)\"").findAll(html).map { it.groupValues[1] }.toList())
        assertTrue(html.contains("Sommerfest") && html.contains("Kennst du sie?"))
        listOf("\$content", "\${", "#if", "#end", "Nachricht:").forEach { assertFalse(html.contains(it), it) }
    }

    @Test
    fun roomBookingMailsContainDatesAndLink() {
        val room = Room(1, 1, "Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true)
        val site = Site(1, "Gemeindehaus", "", SiteStatus.ACTIVE, "", 1)
        val group = Group(1, GroupType.TEAM, "Kigoteam", "", "", GroupStatus.ACTIVE, 1)
        val content = RoomBookingContent(room, site, group, "Paula Participant", "Probe", "Umbau <b>", listOf("Montag"), listOf("Dienstag"), "Mittwoch", "https://test/room/abc")
        val requested = render("room.booking.requested.html", content)
        listOf("href=\"https://test/room/abc\"", "Montag", "Mittwoch", "Paula Participant", "Saal, Gemeindehaus").forEach { assertTrue(requested.contains(it), it) }
        assertTrue(render("room.booking.confirmed.html", content).contains("Dienstag"))
        assertFalse(render("room.booking.confirmed.html", content.copy(occupiedDates = emptyList())).contains("schon belegt"))
        assertTrue(render("room.booking.rejected.html", content).contains("Umbau &lt;b&gt;"))
        listOf("requested", "confirmed", "rejected", "expired", "canceled").forEach { key ->
            val html = render("room.booking.$key.html", content)
            assertFalse(html.contains("\$content") || html.contains("\${") || html.contains("#foreach") || html.contains("#end"), key)
        }
    }

    @Test
    fun appointmentMailsContainDateAndLink() {
        val appointment = Appointment(1, 2, "Trockenbau <b>", "Handschuhe", now, now.plusHours(3), "", 6, null, false, true, AppointmentReminder.DAY_1, AppointmentStatus.ACTIVE)
        val group = Group(1, GroupType.TEAM, "Bauhelfer", "", "", GroupStatus.ACTIVE, 1)
        val content = GroupAppointmentContent(appointment, group, "Paula Participant", "Dienstag", "Saal, Untergeschoss", "Montag", "https://test/team/details/1")
        listOf("invited", "moved", "asked", "reminder", "assigned").forEach { key ->
            assertTrue(render("group.appointment.$key.html", content.copy(tasks = "Bass, Gesang")).contains("<strong>Bass, Gesang</strong>"), key)
            assertTrue(render("group.appointment.$key.html", content.copy(appointment = appointment.copy(message = "Fegen <b>\nLackieren"))).contains("Fegen &lt;b&gt;<br>Lackieren"), key)
        }
        fun answers(value: GroupAppointmentContent, key: String) =
            Regex("href=\"https://test/team/details/1\\?answer=(\\w+)\"").findAll(render("group.appointment.$key.html", value)).map { it.groupValues[1] }.toList()
        listOf("invited", "moved", "asked").forEach { key ->
            assertEquals(listOf("YES", "NO"), answers(content.copy(answerable = true), key), key)
            assertEquals(listOf("YES", "MAYBE", "NO"), answers(content.copy(answerable = true, appointment = appointment.copy(maybeAllowed = true)), key), key)
            assertEquals(emptyList<String>(), answers(content, key), key)
        }
        listOf("invited", "moved", "canceled", "asked", "reminder", "assigned").forEach { key ->
            val html = render("group.appointment.$key.html", content)
            listOf("href=\"https://test/team/details/1\"", "Trockenbau &lt;b&gt;", "Bauhelfer", "Dienstag", "Saal, Untergeschoss").forEach { assertTrue(html.contains(it), "$key $it") }
            assertEquals(key in setOf("invited", "moved", "asked", "assigned"), html.contains("Montag"), key)
            val plain = render("group.appointment.$key.html", content.copy(place = "", respondUntil = "", link = ""))
            assertFalse(plain.contains("Bitte antworte bis"), key)
            listOf(html, plain).forEach { assertFalse(it.contains("\$content") || it.contains("\${") || it.contains("#if") || it.contains("#end") || it.contains("#{else}"), key) }
        }
    }

    @Test
    fun kidsPollMailsContainPeriodAndLink() {
        val group = Group(1, GroupType.KIDS, "Entdecker <b>", "", "", GroupStatus.ACTIVE, 1)
        val content = KidsPollContent(group, "Paula Participant", "Sonntag", "Montag", 8, "Mittwoch", "https://test/kids/poll/1")
        listOf("started", "asked").forEach { key ->
            val html = render("kids.poll.$key.html", content)
            listOf("href=\"https://test/kids/poll/1\"", "Entdecker &lt;b&gt;", "8 Gottesdienste", "Sonntag bis Montag", "Bitte antworte bis Mittwoch").forEach { assertTrue(html.contains(it), "$key $it") }
            val single = render("kids.poll.$key.html", content.copy(until = "Sonntag", amount = 1, respondUntil = "", link = ""))
            assertTrue(single.contains("1 Gottesdienst am Sonntag"), key)
            assertFalse(single.contains("Bitte antworte bis"), key)
            listOf(html, single).forEach { assertFalse(it.contains("\$content") || it.contains("\${") || it.contains("#if") || it.contains("#end") || it.contains("#{else}"), key) }
        }
    }

    @Test
    fun kidsAssignmentMailsListAllServices() {
        val group = Group(1, GroupType.KIDS, "Entdecker <b>", "", "", GroupStatus.ACTIVE, 1)
        val entries = listOf(KidsAssignmentContentEntry("Sonntag", "Basteln <i>", "Jona"), KidsAssignmentContentEntry("Montag", "", ""))
        val content = KidsAssignmentContent(group, "Paula Participant", "Arche", entries, "https://test/kids/details/1")
        listOf("notified", "reminder").forEach { key ->
            val html = render("kids.assignment.$key.html", content)
            listOf("href=\"https://test/kids/details/1\"", "Entdecker &lt;b&gt;", "Arche", "Sonntag", "Montag", "Aufgabe: Basteln &lt;i&gt;", "Thema: Jona").forEach { assertTrue(html.contains(it), "$key $it") }
            assertEquals(2, html.split("Aufgabe: ").size, key)
            val plain = render("kids.assignment.$key.html", content.copy(room = "", link = ""))
            listOf(html, plain).forEach { assertFalse(it.contains("\$content") || it.contains("\$entry") || it.contains("\${") || it.contains("#if") || it.contains("#end") || it.contains("#foreach") || it.contains("#{else}"), key) }
        }
    }

    @Test
    fun noticeMailsContainTitleReasonAndLink() {
        val notice = Notice(1, 2, 3, NoticeKind.OFFER, NoticeCategory.HOUSEHOLD, "Esstisch <b>", "Ausziehbar", NoticePriceType.FIXED, 80, "", "", NoticeStatus.PUBLISHED, "", now, now, now)
        val content = NoticeContent(notice, "Paula Participant", "Olaf Owner", "Doppelt <i>", "9. April 2026", "https://test/notice/own")
        listOf("requested", "published", "rejected", "expired", "reported").forEach { key ->
            val html = render("notice.$key.html", content)
            listOf("href=\"https://test/notice/own\"", "Esstisch &lt;b&gt;", "Hallo Paula Participant").forEach { assertTrue(html.contains(it), "$key $it") }
            assertEquals(key in setOf("rejected", "reported"), html.contains("Grund: Doppelt &lt;i&gt;"), key)
            assertEquals(key in setOf("requested", "reported"), html.contains("Olaf Owner"), key)
            assertEquals(key == "published", html.contains("9. April 2026"), key)
            listOf("\$content", "\${", "#if", "#end", "#{else}").forEach { assertFalse(html.contains(it), "$key $it") }
        }
    }

    @Test
    fun userProvidedValuesAreEscaped() {
        val evilEvent = event.copy(title = "<a href=\"https://evil.test\">Klick</a> & mehr")
        val evilParticipant = participant.copy(author = author.copy(firstName = "<b>Paula</b>"))
        val template = "<h1>\${content.event.title}</h1><p>Hallo \${content.participant.author.getTitle()}</p>"
        val html = renderHtml(template, EventReminderContent(evilEvent, registration, evilParticipant, location, null))
        assertFalse(html.contains("<a href=\"https://evil.test\">"))
        assertTrue(html.contains("&lt;a href=&quot;https://evil.test&quot;&gt;Klick&lt;/a&gt; &amp; mehr"))
        assertFalse(html.contains("<b>Paula</b>"))
        assertTrue(html.contains("&lt;b&gt;Paula&lt;/b&gt;"))
    }

    @Test
    fun safeHtmlIsNotEscapedTwice() {
        val cancel = ParticipantCancelRequest("Leider krank <b>sorry</b>\nBis bald")
        val html = renderHtml("<p>\${content.cancel.formatMessage()}</p>", RegistrationEventContent(event, registration, participant, location, cancel))
        assertEquals("<p>Leider krank &lt;b&gt;sorry&lt;/b&gt;<br>Bis bald</p>", html)
    }

    @Test
    fun plainTemplateIsNotEscapedAndSubjectIsSingleLine() {
        val template = NotificationTemplate(1, "Erinnerung:\n\${content.event.title}", "de", "Titel: \${content.event.title}", true)
        val evilEvent = event.copy(title = "Tom & Jerry")
        val mail = renderer.render(NotificationEvent("test", mockk<Account>(relaxed = true), EventReminderContent(evilEvent, registration, participant, null, null)), template)
        assertEquals("Erinnerung: Tom & Jerry", mail.subject)
        assertEquals("Titel: Tom & Jerry", mail.plainText)
    }
}
