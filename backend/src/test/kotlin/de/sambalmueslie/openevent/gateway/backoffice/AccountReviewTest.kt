package de.sambalmueslie.openevent.gateway.backoffice

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.address.api.AddressChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountInactiveJob
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisableRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledReason
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.account.AccountGuardService
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.api.SettingsAPI
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteVisitCodeGuardService
import de.sambalmueslie.openevent.gateway.portal.visit.VisitGuardService
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.settings.api.SettingChangeRequest
import de.sambalmueslie.openevent.infrastructure.settings.api.ValueType
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDateTime

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class AccountReviewTest : TimeBasedTest() {

    @Inject
    lateinit var guard: AccountGuardService

    @Inject
    lateinit var service: AccountCrudService

    @Inject
    lateinit var addressService: AddressCrudService

    @Inject
    lateinit var job: AccountInactiveJob

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var settingsService: SettingsService

    @Inject
    lateinit var visitCodeGuard: SiteVisitCodeGuardService

    @Inject
    lateinit var visitGuard: VisitGuardService

    private val admin = getAuthentication("office@review.de", "office-id", true, "account.admin")
    private val user = getAuthentication("new@review.de", "new-id", true, "event.read")

    private val request = AccountDisableRequest(AccountDisabledReason.MISUSE, " Notiz ")

    private lateinit var now: LocalDateTime
    private lateinit var office: Account
    private lateinit var account: Account

    @BeforeEach
    fun setup() {
        now = provider.now()
        office = login(admin)
        account = login(user)
    }

    private fun login(auth: Authentication) = service.validate(auth, "de").account

    private fun status(id: Long = account.id) = service.get(id)!!.status

    private fun ids(status: AccountStatus, search: String = "") = guard.getByStatus(admin, status, search, Pageable.from(0, 100)).map { it.account.id }.toSet()

    @Test
    fun officeConfirmsNewAccounts() {
        val guest = service.getOrCreate(office, "Gast", "Ohne", "guest@review.de")
        assertTrue(ids(AccountStatus.NEW).containsAll(listOf(office.id, account.id)))
        assertTrue(guest.id !in ids(AccountStatus.NEW))
        assertEquals("new@review.de", guard.getReview(admin, account.id)!!.account.email)

        assertEquals(1, guard.confirm(admin, setOf(account.id, service.getSystemAccount().id)))
        assertEquals(0, guard.confirm(admin, setOf(account.id)))
        val info = guard.getReview(admin, account.id)!!
        assertEquals(listOf(AccountStatus.CONFIRMED, now, "test-first-name test-last-name"), listOf(info.status, info.confirmed, info.confirmedBy))
        assertTrue(account.id in ids(AccountStatus.CONFIRMED) && account.id !in ids(AccountStatus.NEW))
        assertThrows<InsufficientPermissionsException> { guard.confirm(user, setOf(account.id)) }
        assertThrows<InsufficientPermissionsException> { guard.getByStatus(user, AccountStatus.NEW, "", Pageable.from(0)) }
    }

    @Test
    fun unusedAccountIsDeletedWithItsProfile() {
        assertThrows<InsufficientPermissionsException> { guard.delete(user, account.id) }
        assertThrows<InvalidRequestException> { guard.delete(admin, office.id) }
        assertThrows<InvalidRequestException> { guard.delete(admin, service.getSystemAccount().id) }
        assertNull(guard.delete(admin, -1))
        assertEquals(account.id, guard.delete(admin, account.id)!!.id)
        assertNull(service.get(account.id))
    }

    @Test
    fun accountInUseIsNotDeleted() {
        addressService.create(account, account, AddressChangeRequest("Weg", "1", "12345", "Ort", "Deutschland", "", 0.0, 0.0))
        assertThrows<InvalidRequestException> { guard.delete(admin, account.id) }
    }

    @Test
    fun searchFindsNameAndEmailWithinTheStatus() {
        val guest = service.getOrCreate(office, "Gast", "Ohne", "guest@review.de")
        service.rename(office, account.id, "Pia", "Neu_mann")
        assertEquals(setOf(account.id), ids(AccountStatus.NEW, "NEW@review"))
        assertEquals(setOf(account.id), ids(AccountStatus.NEW, " pia neu_ "))
        assertEquals(setOf(office.id, account.id), ids(AccountStatus.NEW, "@review.de"))
        assertTrue(guest.id !in ids(AccountStatus.NEW, "guest"))
        assertEquals(emptySet<Long>(), ids(AccountStatus.NEW, "%"))
        assertEquals(emptySet<Long>(), ids(AccountStatus.CONFIRMED, "pia"))
        assertEquals(2, guard.getByStatus(admin, AccountStatus.NEW, "@review.de", Pageable.from(0, 1)).totalSize)
    }

    @Test
    fun disabledStaysUntilTheOfficeChangesIt() {
        guard.confirm(admin, setOf(account.id))
        assertEquals(AccountStatus.DISABLED, guard.disable(admin, account.id, request)!!.status)
        val info = guard.getReview(admin, account.id)!!.disabled!!
        assertEquals(listOf(now, "test-first-name test-last-name", AccountDisabledReason.MISUSE, "Notiz"), listOf(info.timestamp, info.by, info.reason, info.note))
        assertEquals("Neu", guard.disable(admin, account.id, request.copy(note = "Neu"))!!.disabled!!.note)
        assertThrows<InvalidRequestException> { guard.disable(admin, account.id, request.copy(note = "x".repeat(2001))) }
        login(user)
        assertEquals(AccountStatus.DISABLED, status())
        every { provider.now() } returns now.plusYears(3)
        job.process()
        assertEquals(AccountStatus.DISABLED, status())
        assertTrue(service.isDisabled(user))
        assertTrue(service.isDisabled(getAuthentication("new@review.de", "second-id", true)))
        assertThrows<InsufficientPermissionsException> { guard.enable(user, account.id) }
        assertEquals(AccountStatus.CONFIRMED, guard.enable(admin, account.id)!!.status)
        assertNull(guard.getReview(admin, account.id)!!.disabled)
        job.process()
        assertEquals(AccountStatus.CONFIRMED, status())
        assertThrows<InvalidRequestException> { guard.disable(admin, office.id, request) }
        assertThrows<InvalidRequestException> { guard.disable(admin, service.getSystemAccount().id, request) }
        assertThrows<InsufficientPermissionsException> { guard.disable(user, office.id, request) }
        assertNull(guard.disable(admin, 0, request))
    }

    @Test
    fun unusedAccountsPauseUntilTheNextLogin() {
        val guest = service.getOrCreate(office, "Gast", "Ohne", "guest@review.de")
        guard.confirm(admin, setOf(account.id))
        every { provider.now() } returns now.plusDays(89)
        job.process()
        assertEquals(AccountStatus.CONFIRMED, status())
        every { provider.now() } returns now.plusDays(91)
        job.process()
        assertEquals(listOf(AccountStatus.INACTIVE, AccountStatus.INACTIVE, AccountStatus.NEW), listOf(account.id, office.id, guest.id).map { status(it) })
        login(user)
        login(admin)
        assertEquals(listOf(AccountStatus.CONFIRMED, AccountStatus.NEW), listOf(account.id, office.id).map { status(it) })
    }

    @Test
    fun nameAndEmailFollowTheLogin() {
        fun info() = guard.getReview(admin, account.id)!!.account
        service.rename(office, account.id, "Pia", "Neu")
        assertEquals(listOf("Pia", "Neu", "new@review.de"), listOf(info().firstName, info().lastName, info().email))
        login(getAuthentication("pia@review.de", "new-id", false))
        assertEquals("new@review.de", info().email)
        login(getAuthentication("office@review.de", "new-id", true))
        assertEquals("new@review.de", info().email)
        login(getAuthentication("pia@review.de", "new-id", true))
        assertEquals(listOf("Pia", "pia@review.de"), listOf(info().firstName, info().email))
    }

    @Test
    fun scannedCodeIsOnlyAHintForTheOffice() {
        val siteAdmin = getAuthentication("office@review.de", "office-id", true, "account.admin", "site.admin")
        val site = SiteTestData.create(siteService, office)
        fun visits() = guard.getReview(admin, account.id)!!.visits.map { it.site to it.visited }
        assertThrows<InsufficientPermissionsException> { visitCodeGuard.create(user, site.id) }
        assertThrows<InvalidRequestException> { visitCodeGuard.create(siteAdmin, site.id) }
        settingsService.create(SettingChangeRequest(SettingsAPI.SETTINGS_URL_PORTAL, "https://portal.test/", ValueType.URL))
        assertNull(visitCodeGuard.get(siteAdmin, site.id))
        assertNull(visitCodeGuard.getPdf(siteAdmin, site.id))

        val old = visitCodeGuard.create(siteAdmin, site.id)!!.url
        val url = visitCodeGuard.create(siteAdmin, site.id)!!.url
        assertTrue(url.startsWith("https://portal.test/visit/"))
        assertEquals(url, visitCodeGuard.get(siteAdmin, site.id)!!.url)
        assertEquals("%PDF", String(visitCodeGuard.getPdf(siteAdmin, site.id)!!.inputStream.readNBytes(4)))

        val token = url.substringAfterLast("/")
        assertNull(visitGuard.visit(user, old.substringAfterLast("/")))
        assertEquals(site.name, visitGuard.visit(user, token)!!.site)
        assertEquals(listOf(site.name to now), visits())
        assertEquals(AccountStatus.NEW, status())
        every { provider.now() } returns now.plusDays(1)
        visitGuard.visit(user, token)
        assertEquals(listOf(site.name to now.plusDays(1)), visits())

        guard.confirm(admin, setOf(account.id))
        every { provider.now() } returns now.plusDays(2)
        assertEquals(site.name, visitGuard.visit(user, token)!!.site)
        assertEquals(listOf(site.name to now.plusDays(1)), visits())

        siteService.update(office, site.id, SiteTestData.createRequest(status = SiteStatus.ARCHIVED))
        assertNull(visitGuard.visit(user, token))
        siteService.update(office, site.id, SiteTestData.createRequest())
        visitCodeGuard.delete(siteAdmin, site.id)
        assertNull(visitGuard.visit(user, token))
        siteService.delete(office, site.id)
        assertEquals(emptyList<Any>(), visits())
    }
}
