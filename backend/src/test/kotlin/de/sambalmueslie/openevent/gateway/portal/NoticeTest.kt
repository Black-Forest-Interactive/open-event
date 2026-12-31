package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.notice.NoticeService
import de.sambalmueslie.openevent.core.module.notice.api.*
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.*
import de.sambalmueslie.openevent.core.platform.notification.NotificationTemplateCrudService
import de.sambalmueslie.openevent.core.platform.notification.NotificationTypeCrudService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTemplateChangeRequest
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.portal.notice.NoticeGuardService
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@MicronautTest
class NoticeTest : TimeBasedTest() {

    @Inject
    lateinit var guard: NoticeGuardService

    @Inject
    lateinit var service: NoticeService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var typeService: NotificationTypeCrudService

    @Inject
    lateinit var templateService: NotificationTemplateCrudService

    private val mailSender = mockk<MailSender>(relaxed = true)

    @MockBean(MailSender::class)
    fun mailSender(): MailSender = mailSender

    private val office = auth("office")
    private val author = auth("author")
    private val reader = auth("reader")
    private val newcomer = auth("newcomer")

    private lateinit var system: Account
    private lateinit var site: Site

    @BeforeEach
    fun setup() {
        system = accountService.getSystemAccount()
        listOf(office, author, reader, newcomer).forEach { createAccount(it) }
        listOf(office, author, reader).forEach { accountService.confirm(system, account(it).id) }
        site = SiteTestData.create(siteService, system, SiteTestData.createRequest())
        val set = siteService.createPermissionSet(system, site, PermissionSetChangeRequest("office", "", setOf("notice.manage")))
        permissionSetService.assign(set, account(office))
        listOf("requested", "published", "rejected", "expired", "reported").forEach {
            val type = typeService.findByKey("notice.$it")!!
            if (templateService.getAll(Pageable.unpaged()).none { t -> t.subject == it }) templateService.create(system, type, NotificationTemplateChangeRequest(it, "de", "\${content.notice.title}|\${content.reason}|\${content.link}", true))
        }
    }

    private fun auth(name: String) = getAuthentication("$name@test.de", "notice-$name", true)

    private fun createAccount(auth: Authentication) {
        val externalId = auth.attributes["sub"].toString()
        val name = externalId.removePrefix("notice-")
        accountService.setup(
            system, AccountSetupRequest(AccountChangeRequest(name, "", externalId), ProfileChangeRequest(email = "$name@test.de", firstName = name, lastName = "Test", language = "de"))
        )
    }

    private fun account(auth: Authentication) = accountStorage.findByExternalId(auth.attributes["sub"].toString())!!

    private fun request(title: String = "Esstisch", price: Int? = 80, type: NoticePriceType? = NoticePriceType.NEGOTIABLE) =
        NoticeChangeRequest(site.id, NoticeKind.OFFER, NoticeCategory.HOUSEHOLD, title, "Eiche, ausziehbar", type, price, "Weststadt", "0711 1234")

    private fun create(title: String = "Esstisch") = guard.create(author, request(title))!!.id

    private fun publish(title: String = "Esstisch") = create(title).also { guard.confirm(office, it) }

    private fun mails(action: () -> Unit): List<Triple<Mail, String, String>> {
        val mails = mutableListOf<Mail>()
        val recipients = mutableListOf<List<MailParticipant>>()
        clearMocks(mailSender)
        every { mailSender.send(capture(mails), capture(recipients), any(), any()) } returns Unit
        action()
        return mails.zip(recipients).map { (mail, to) -> Triple(mail, mail.subject, to.single().address.substringBefore("@")) }
    }

    private fun keys(action: () -> Unit) = mails(action).map { it.second to it.third }

    @Test
    fun noticeIsOnlyVisibleAfterApproval() {
        var id = 0L
        assertEquals(listOf("requested" to "office"), keys { id = create() })
        assertEquals(NoticeStatus.REQUESTED, guard.getOwn(author).single().status)
        assertTrue(guard.getAll(reader).isEmpty() && guard.getAll(author).isEmpty())
        assertNull(guard.get(reader, id))
        assertEquals(listOf(id), guard.getRequests(office).map { it.id })
        assertTrue(guard.getRequests(reader).isEmpty())
        assertEquals(listOf(true, false), listOf(office, reader).map { guard.getAccess(it)!!.canManage })
        assertEquals(1, guard.getAccess(office)!!.openRequests)
        assertThrows<IllegalAccessException> { guard.confirm(author, id) }

        assertEquals(listOf("published" to "author"), keys { guard.confirm(office, id) })
        val notice = guard.getAll(reader).single()
        assertEquals("Esstisch", notice.title)
        assertEquals(timestamp.plusDays(30), notice.expires)
        assertEquals("author Test", notice.author?.name)
        assertEquals("0711 1234", notice.phone)
        assertFalse(notice.own)
        assertThrows<InvalidRequestException> { guard.confirm(office, id) }
    }

    @Test
    fun rejectedNoticeCanBeRevised() {
        val id = create()
        assertThrows<InvalidRequestException> { guard.reject(office, id, " ") }
        val mail = mails { guard.reject(office, id, "Doppelt") }.single()
        assertEquals("rejected" to "author", mail.second to mail.third)
        assertTrue(mail.first.plainText!!.startsWith("Esstisch|Doppelt|"))
        assertEquals("Doppelt", guard.getOwn(author).single().reason)
        assertEquals(listOf("requested" to "office"), keys { guard.update(author, id, request("Neuer Tisch")) })
        val own = guard.getOwn(author).single()
        assertEquals(Triple(NoticeStatus.REQUESTED, "", "Neuer Tisch"), Triple(own.status, own.reason, own.title))
        assertEquals(emptyList<Any>(), keys { guard.update(author, id, request("Tisch")) })
    }

    @Test
    fun changedNoticeNeedsANewApproval() {
        val id = publish()
        guard.update(author, id, request("Anderes"))
        assertTrue(guard.getAll(reader).isEmpty())
        assertEquals(listOf(id), guard.getRequests(office).map { it.id })
    }

    @Test
    fun everySiteApprovesItsOwnNotices() {
        val other = SiteTestData.create(siteService, system, SiteTestData.createRequest(name = "Zweite Site"))
        val set = siteService.createPermissionSet(system, other, PermissionSetChangeRequest("other", "", setOf("notice.manage")))
        permissionSetService.assign(set, account(reader))
        assertTrue(guard.getAccess(author)!!.sites.map { it.id }.containsAll(listOf(site.id, other.id)))

        var id = 0L
        assertEquals(listOf("requested" to "reader"), keys { id = guard.create(author, request().copy(siteId = other.id))!!.id })
        assertTrue(guard.getRequests(office).isEmpty())
        assertEquals(listOf(0, 1), listOf(office, reader).map { guard.getAccess(it)!!.openRequests })
        assertNull(guard.get(office, id))
        assertThrows<IllegalAccessException> { guard.confirm(office, id) }

        assertEquals(listOf("requested" to "office"), keys { guard.update(author, id, request()) })
        assertThrows<IllegalAccessException> { guard.confirm(reader, id) }
        assertEquals(emptyList<Any>(), keys { guard.update(author, id, request("Tisch")) })
        guard.update(author, id, request().copy(siteId = other.id))
        guard.confirm(reader, id)
        assertEquals("Zweite Site", guard.getAll(office).single().siteName)
        assertEquals(listOf("reported" to "reader"), keys { guard.report(office, id, "Gewerblich") })
        assertThrows<IllegalAccessException> { guard.dismissReports(office, id) }

        siteService.update(system, other.id, SiteTestData.createRequest(name = "Zweite Site", status = SiteStatus.ARCHIVED))
        assertTrue(guard.getAll(office).isEmpty())
        assertNull(guard.get(office, id))
        assertEquals(id, guard.getOwn(author).single().id)
        assertThrows<InvalidRequestException> { guard.update(author, id, request().copy(siteId = other.id)) }
        siteService.delete(system, other.id)
        assertNull(service.get(id))
    }

    @Test
    fun newAccountsSeeNoContact() {
        val id = publish()
        val notice = guard.getAll(newcomer).single()
        assertNull(notice.author)
        assertEquals("", notice.phone)
        assertFalse(guard.getAccess(newcomer)!!.canContact)
        assertThrows<IllegalAccessException> { guard.sendMessage(newcomer, id, "Hallo") }
        assertEquals(NoticeStatus.REQUESTED, guard.create(newcomer, request())!!.status)
    }

    @Test
    fun messageIsMailedWithReplyAddress() {
        val id = publish()
        val mail = mails { guard.sendMessage(reader, id, " Noch da? ") }.single()
        assertEquals("author", mail.third)
        assertEquals("reader@test.de", mail.first.replyTo?.address)
        assertTrue(mail.first.plainText!!.startsWith("Noch da?\n"))
        assertThrows<InvalidRequestException> { guard.sendMessage(reader, id, " ") }
        assertThrows<InvalidRequestException> { guard.sendMessage(author, id, "Ich") }
        assertNull(guard.sendMessage(reader, create("Verborgen"), "Hallo"))
    }

    @Test
    fun reportsReachTheOffice() {
        val id = publish()
        assertEquals(listOf("reported" to "office"), keys { guard.report(reader, id, "Gewerblich") })
        assertEquals(emptyList<Any>(), keys { guard.report(reader, id, "Noch mal") })
        assertThrows<InvalidRequestException> { guard.report(author, id, "Ich") }
        assertEquals(listOf("reader Test" to "Gewerblich"), guard.getRequests(office).single().reports.map { it.name to it.reason })
        assertTrue(guard.get(author, id)!!.reports.isEmpty())
        assertThrows<IllegalAccessException> { guard.dismissReports(author, id) }

        guard.dismissReports(office, id)
        assertTrue(guard.getRequests(office).isEmpty())
        guard.report(reader, id, "Doch")
        guard.reject(office, id, "Gewerblich")
        assertTrue(guard.getAll(reader).isEmpty() && guard.getRequests(office).isEmpty())
    }

    @Test
    fun doneAndExpiredNoticesDisappear() {
        val id = publish()
        guard.setDone(author, id, true)
        assertTrue(guard.getAll(reader).isEmpty())
        guard.setDone(author, id, false)
        assertEquals(1, guard.getAll(reader).size)
        assertNull(guard.setDone(reader, id, true))

        every { provider.now() } returns timestamp.plusDays(30)
        assertTrue(guard.getAll(reader).isEmpty())
        assertNull(guard.get(reader, id))
        assertEquals(listOf("expired" to "author"), keys { service.expireOverdue(system) })
        assertEquals(NoticeStatus.EXPIRED, guard.getOwn(author).single().status)
        assertEquals(emptyList<Any>(), keys { service.expireOverdue(system) })
        assertThrows<InvalidRequestException> { guard.setDone(author, id, true) }
    }

    @Test
    fun onlyTheAuthorChangesAndDisabledAuthorsAreHidden() {
        val id = publish()
        assertNull(guard.update(reader, id, request("X")))
        assertNull(guard.delete(reader, id))
        accountService.disable(system, account(author).id, AccountDisableRequest(AccountDisabledReason.entries.first()))
        assertTrue(guard.getAll(reader).isEmpty())
        assertNull(guard.get(reader, id))
        accountService.enable(system, account(author).id)
        assertEquals(1, guard.getAll(reader).size)
        guard.delete(author, id)
        assertNull(service.get(id))
    }

    @Test
    fun invalidNoticesAreRejected() {
        listOf(
            request(" "), request("x".repeat(51)), request().copy(description = " "), request().copy(description = "x".repeat(2001)),
            request(price = null), request(price = 0), request().copy(siteId = -1), request().copy(place = "x".repeat(256)),
        ).forEach { assertThrows<InvalidRequestException> { guard.create(author, it) } }
        val free = guard.create(author, request(price = 5, type = NoticePriceType.FREE))!!
        assertNull(free.price)
        assertNull(guard.create(author, request(type = null))!!.priceType)
    }
}
