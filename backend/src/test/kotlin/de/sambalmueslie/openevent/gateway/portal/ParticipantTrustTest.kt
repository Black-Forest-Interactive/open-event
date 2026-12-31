package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.notification.ParticipantReviewContent
import de.sambalmueslie.openevent.core.module.event.notification.RegistrationEventContent
import de.sambalmueslie.openevent.core.module.event.notification.RegistrationNotificationHandler
import de.sambalmueslie.openevent.core.module.event.notification.TicketMailService
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantAddRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantRepository
import de.sambalmueslie.openevent.core.module.event.participant.review.ParticipantReviewService
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.ticket.cancel.TicketCancelService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisableRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledReason
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.account.AccountGuardService
import de.sambalmueslie.openevent.gateway.external.participant.ExternalParticipantReviewService
import de.sambalmueslie.openevent.gateway.external.participant.PublicParticipantReviewStatus
import de.sambalmueslie.openevent.gateway.portal.event.EventGuardService
import de.sambalmueslie.openevent.gateway.portal.registration.RegistrationGuardService
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.EventTestData
import de.sambalmueslie.openevent.testdata.LocationTestData
import de.sambalmueslie.openevent.testdata.ParticipantTestData
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.UUID

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class ParticipantTrustTest : TimeBasedTest() {

    @Inject
    lateinit var accounts: AccountCrudService

    @Inject
    lateinit var events: EventCrudService

    @Inject
    lateinit var registrations: RegistrationCrudService

    @Inject
    lateinit var repository: ParticipantRepository

    @Inject
    lateinit var reviews: ParticipantReviewService

    @Inject
    lateinit var external: ExternalParticipantReviewService

    @Inject
    lateinit var guard: RegistrationGuardService

    @Inject
    lateinit var eventGuard: EventGuardService

    @Inject
    lateinit var backoffice: AccountGuardService

    @Inject
    lateinit var ticketMails: TicketMailService

    private val admin = getAuthentication("office@trust.de", "trust-office", true, "account.admin")
    private val host = getAuthentication("host@trust.de", "trust-host", true, "event.read", "event.write", "registration.read", "registration.write")
    private val visitor = getAuthentication("visitor@trust.de", "trust-visitor", true, "event.read", "registration.read", "registration.write")

    private lateinit var office: Account
    private lateinit var owner: Account
    private lateinit var guest: Account
    private lateinit var event: Event
    @Inject
    lateinit var cancels: TicketCancelService

    private val sent = mutableListOf<NotificationEvent<*>>()

    @BeforeEach
    fun setup() {
        office = login(admin)
        owner = login(host)
        guest = login(visitor)
        event = create()
        sent.clear()
        val notifications = mockk<NotificationService>()
        every { notifications.process(any<NotificationEvent<Any>>(), any()) } answers { sent.add(firstArg()) }
        every { notifications.processPersonal(any<NotificationEvent<Any>>(), any()) } answers { sent.add(firstArg()) }
        val links = spyk(reviews)
        every { links.createLink(any()) } returns "https://test/participant/abc"
        RegistrationNotificationHandler(registrations, events, notifications, ticketMails, links, cancels, provider)
    }

    private fun create(public: Boolean = false): Event {
        val start = provider.now().plusDays(3)
        val location = LocationTestData.createRequest(street = "Hauptstraße", streetNumber = "7", zip = "12345", city = "Musterstadt").copy(publicAddress = public)
        return EventTestData.create(events, owner, EventTestData.createRequest(start = start, finish = start.plusHours(2), location = location))
    }

    private fun login(auth: Authentication) = accounts.validate(auth, "de").account

    private fun registrationId(e: Event = event) = registrations.findByEvent(e)!!.id

    private fun join(e: Event = event) = guard.addParticipant(visitor, registrationId(e), ParticipantTestData.participateRequest(1))!!.participant!!

    private fun token(participant: Participant) = repository.findById(participant.id).get().reviewToken

    private fun location(e: Event = event) = eventGuard.getInfo(visitor, e.id)!!.location!!

    private fun keys() = sent.map { it.key.removePrefix("registration.participant.") }.distinct()

    private fun mailLocation() = (sent.last { it.key.endsWith("accepted") }.content as RegistrationEventContent).location.format()

    @Test
    fun hostDecidesByLink() {
        assertEquals(listOf("", "", "12345", 0.0, true), location().let { listOf(it.street, it.streetNumber, it.zip, it.lat, it.addressHidden) })
        assertFalse(eventGuard.getInfo(host, event.id)!!.location!!.addressHidden)
        val participant = join()
        assertEquals(ParticipantTrust.OPEN, participant.trust)
        assertTrue(location().addressHidden)
        assertNull(eventGuard.getContact(visitor, event.id))
        assertEquals(listOf("review", "accepted"), keys())
        assertEquals("https://test/participant/abc", (sent.first().content as ParticipantReviewContent).link)
        assertEquals("12345 Musterstadt", mailLocation())
        assertFalse(String(sent.last().attachments.first().data).contains("Hauptstraße"))

        sent.clear()
        val token = token(participant)
        val open = external.get(token)!!
        assertEquals(listOf(true, "visitor@trust.de", PublicParticipantReviewStatus.OPEN), listOf(open.decidable, open.email, open.status))
        val known = external.setTrust(token, ParticipantTrust.KNOWN)!!
        assertEquals(listOf(false, PublicParticipantReviewStatus.KNOWN), listOf(known.decidable, known.status))
        assertEquals(listOf("accepted"), keys())
        assertEquals("Hauptstraße 7, 12345 Musterstadt", mailLocation())
        assertEquals("Hauptstraße", location().street)
        assertNotNull(eventGuard.getContact(visitor, event.id))
        assertTrue(location(create()).addressHidden)
        assertEquals(1, backoffice.getReview(admin, guest.id)!!.knownBy.size)
        assertNull(accounts.get(guest.id)!!.confirmed)

        assertEquals(PublicParticipantReviewStatus.KNOWN, external.reject(token)!!.status)
        assertEquals(1, registrations.getParticipants(registrationId()).size)
        assertNull(external.get(UUID.randomUUID().toString()))
    }

    @Test
    fun confirmingTheAccountEndsTheQuestion() {
        val token = token(join())
        sent.clear()
        backoffice.confirm(admin, setOf(guest.id))
        assertEquals(listOf("accepted"), keys())
        assertEquals("Hauptstraße 7, 12345 Musterstadt", mailLocation())
        val review = external.get(token)!!
        assertEquals(listOf(false, PublicParticipantReviewStatus.ACCEPTED), listOf(review.decidable, review.status))
        assertTrue(backoffice.getReview(admin, guest.id)!!.knownBy.isEmpty())
        val next = create()
        assertFalse(location(next).addressHidden)
        sent.clear()
        assertEquals(ParticipantTrust.ACCEPTED, join(next).trust)
        assertEquals(listOf("changed", "accepted"), keys())
    }

    @Test
    fun rejectingRemovesTheRegistration() {
        val token = token(join())
        sent.clear()
        assertEquals(PublicParticipantReviewStatus.REJECTED, external.reject(token)!!.status)
        assertTrue(registrations.getParticipants(registrationId()).isEmpty())
        assertTrue("declined" in keys())
        assertNull(external.get(token))
    }

    @Test
    fun hostDecidesInThePortal() {
        val participant = join()
        val id = registrationId()
        assertThrows<IllegalAccessException> { guard.setTrust(visitor, id, participant.id, ParticipantTrust.KNOWN) }
        assertThrows<InvalidRequestException> { guard.setTrust(host, id, participant.id, ParticipantTrust.OPEN) }
        assertNull(guard.setTrust(host, id, 0, ParticipantTrust.KNOWN))
        assertEquals(ParticipantTrust.ACCEPTED, guard.setTrust(host, id, participant.id, ParticipantTrust.ACCEPTED)!!.trust)
        assertFalse(location().addressHidden)
        assertTrue(backoffice.getReview(admin, guest.id)!!.knownBy.isEmpty())
        assertEquals(PatchRequest(ParticipantTrust.KNOWN).value, guard.setTrust(host, id, participant.id, ParticipantTrust.KNOWN)!!.trust)
    }

    @Test
    fun hostRemovesWithReasonAndDecidesAboutTheMail() {
        val id = registrationId()
        val participant = join()
        sent.clear()
        assertThrows<IllegalAccessException> { guard.moderationRemoveParticipant(visitor, id, participant.id) }
        assertThrows<InvalidRequestException> { guard.moderationRemoveParticipant(host, id, participant.id, ParticipantCancelRequest("x".repeat(1001))) }
        guard.moderationRemoveParticipant(host, id, participant.id, ParticipantCancelRequest("Leider voll"))
        val content = sent.single { it.key.endsWith("declined") }.content as RegistrationEventContent
        assertEquals(true to "Leider voll", content.removedByHost to content.cancel?.message)

        val next = join()
        sent.clear()
        guard.moderationRemoveParticipant(host, id, next.id, ParticipantCancelRequest(notify = false))
        assertFalse("declined" in keys())
        assertTrue(registrations.getParticipants(id).isEmpty())

        join()
        sent.clear()
        guard.cancelParticipant(visitor, id, ParticipantCancelRequest("Krank", false))
        assertFalse((sent.single { it.key.endsWith("declined") }.content as RegistrationEventContent).removedByHost)
    }

    @Test
    fun publicAddressesAndAddedPeopleNeedNoAnswer() {
        val public = create(true)
        assertEquals("Hauptstraße", location(public).street)
        assertEquals(ParticipantTrust.ACCEPTED, join(public).trust)
        guard.moderationParticipateManual(host, registrationId(), ParticipantAddRequest("Vis", "Itor", "visitor@trust.de", "", "", 1, ""))
        assertEquals(ParticipantTrust.KNOWN, registrations.getParticipants(registrationId()).single().trust)
        assertFalse(location().addressHidden)
    }

    @Test
    fun linkEndsWithTheEventAndWithTheHost() {
        val token = token(join())
        accounts.disable(office, owner.id, AccountDisableRequest(AccountDisabledReason.OTHER))
        assertNull(external.get(token))
        accounts.enable(office, owner.id)
        assertTrue(external.get(token)!!.decidable)
        val now = provider.now()
        every { provider.now() } returns now.plusDays(4)
        assertFalse(external.setTrust(token, ParticipantTrust.KNOWN)!!.decidable)
        assertEquals(ParticipantTrust.OPEN, registrations.getParticipants(registrationId()).single().trust)
    }
}
