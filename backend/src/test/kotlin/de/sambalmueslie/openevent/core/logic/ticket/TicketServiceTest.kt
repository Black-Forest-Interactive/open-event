package de.sambalmueslie.openevent.core.logic.ticket

import de.sambalmueslie.openevent.core.module.event.registration.RegistrationChangeListener
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateStatus
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.EventTestData
import de.sambalmueslie.openevent.testdata.ParticipantTestData
import de.sambalmueslie.openevent.testdata.RegistrationTestData
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import jakarta.inject.Inject
import java.time.temporal.ChronoUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors

@MicronautTest(transactional = false)
class TicketServiceTest : TimeBasedTest() {

    companion object {
        private const val SUMMER_OFFSET = 2L
    }

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var eventService: EventCrudService

    @Inject
    lateinit var registrationService: RegistrationCrudService

    @Inject
    lateinit var participantRepository: ParticipantRepository

    @Inject
    lateinit var service: TicketService

    @Inject
    lateinit var settingsService: TicketSettingsService

    private lateinit var owner: Account
    private lateinit var guest: Account
    private lateinit var other: Account
    private lateinit var event: Event
    private lateinit var registration: Registration

    @BeforeEach
    fun setup() {
        val key = System.nanoTime()
        owner = accountStorage.create(AccountTestData.accountRequest(externalId = "ticket-owner-$key"))
        guest = accountStorage.create(AccountTestData.accountRequest(externalId = "ticket-guest-$key"))
        other = accountStorage.create(AccountTestData.accountRequest(externalId = "ticket-other-$key"))
        event = EventTestData.create(eventService, owner, EventTestData.createRequest(location = null))
        registration = configure(4)
    }

    private fun configure(maxGuestAmount: Int, ticketsEnabled: Boolean = true) =
        registrationService.updateByEvent(owner, event, RegistrationTestData.updateRequest(maxGuestAmount, ticketsEnabled = ticketsEnabled))

    private fun book(account: Account, size: Long, actor: Account = account) =
        registrationService.addParticipant(actor, registration.id, account, ParticipantTestData.participateRequest(size))!!

    private fun tickets(status: TicketStatus = TicketStatus.VALID): List<Ticket> = service.get(registration).filter { it.status == status }

    private fun remaining(minutes: Long) = every { provider.now() } returns event.start.minusHours(SUMMER_OFFSET).minusMinutes(minutes)

    @Test
    fun everyPersonGetsOneTicket() {
        val participant = book(guest, 2).participant!!

        val tickets = tickets()
        assertEquals(listOf("OE-T-${event.id}-0001", "OE-T-${event.id}-0002"), tickets.map { it.code })
        assertEquals(listOf(participant.author.getTitle(), ""), tickets.map { it.name })
        assertTrue(tickets.all { it.participantId == participant.id && it.checkedIn == null })
        assertEquals(2, tickets.map { it.token }.toSet().size)

        book(guest, 3)
        assertEquals(tickets, tickets().take(2))
        assertEquals(3, tickets().size)
    }

    @Test
    fun ticketsAreOnlyCreatedWhenEnabled() {
        configure(4, ticketsEnabled = false)
        book(guest, 2)
        assertTrue(service.get(registration).isEmpty())

        configure(4)
        assertEquals(2, tickets().size)

        configure(4, ticketsEnabled = false)
        assertEquals(2, tickets().size)
        book(guest, 3)
        assertEquals(2, tickets().size)
        registrationService.removeParticipant(guest, registration.id, guest)
        assertEquals(2, tickets(TicketStatus.CANCELED).size)
    }

    @Test
    fun ticketsStayAfterTheParticipantIsGone() {
        book(guest, 2)
        val otherParticipant = book(other, 1).participant!!

        registrationService.removeParticipant(guest, registration.id, guest)
        assertEquals(2, tickets(TicketStatus.CANCELED).size)
        assertTrue(tickets(TicketStatus.CANCELED).all { it.participantId == null })
        assertEquals(1, tickets().size)

        registrationService.removeParticipant(owner, registration.id, otherParticipant.id)
        assertEquals(1, tickets(TicketStatus.REVOKED).size)
        assertTrue(tickets().isEmpty())

        book(guest, 1)
        assertEquals("OE-T-${event.id}-0004", tickets().single().code)
    }

    @Test
    fun smallerBookingLosesTheLastTickets() {
        val participant = book(guest, 3).participant!!
        book(guest, 2)
        assertEquals(listOf("OE-T-${event.id}-0003"), tickets(TicketStatus.CANCELED).map { it.code })

        registrationService.changeParticipant(owner, registration.id, participant.id, ParticipantTestData.participateRequest(1))
        assertEquals(listOf("OE-T-${event.id}-0002"), tickets(TicketStatus.REVOKED).map { it.code })
        assertEquals(1, tickets().size)
    }

    @Test
    fun waitingListGetsTicketsWhenMovingUp() {
        book(guest, 3)
        assertEquals(ParticipateStatus.WAITING_LIST, book(other, 2).status)
        assertEquals(3, tickets().size)

        registrationService.removeParticipant(guest, registration.id, guest)
        val moved = registrationService.getParticipants(registration.id).single()
        assertEquals(listOf(moved.id, moved.id), tickets().map { it.participantId })
    }

    @Test
    fun givingUpAPlaceKeepsTheOthersDespiteAWaitingList() {
        val late = accountStorage.create(AccountTestData.accountRequest(externalId = "ticket-late-${System.nanoTime()}"))
        val participant = book(guest, 4).participant!!
        assertEquals(ParticipateStatus.WAITING_LIST, book(other, 2).status)
        assertEquals(ParticipateStatus.WAITING_LIST, book(late, 2).status)

        val revoked = tickets().last().id
        registrationService.revokeTickets(owner, registration.id, TicketRevokeRequest(setOf(revoked)))
        assertEquals(3, tickets().count { it.participantId == participant.id })
        assertEquals(3, tickets().size)

        registrationService.returnTicket(guest, registration.id, tickets().last().id)
        assertEquals(2, tickets().count { it.participantId == participant.id })
        assertEquals(4, tickets().size)
    }

    @Test
    fun waitingListGetsTicketsWhenTheEventGrows() {
        book(guest, 3)
        book(other, 2)
        val request = EventTestData.createRequest(location = null, registration = RegistrationTestData.updateRequest(5))
        eventService.update(owner, event.id, request)
        assertEquals(5, tickets().size)
    }

    @Test
    fun eventCannotShrinkBelowItsTickets() {
        book(guest, 3)
        val request = EventTestData.createRequest(location = null, title = "Neuer Titel", registration = RegistrationTestData.updateRequest(2))
        assertThrows(InvalidRequestException::class.java) { eventService.update(owner, event.id, request) }
        assertEquals(event.title, eventService.get(event.id)!!.title)
        assertEquals(4, registrationService.get(registration.id)!!.maxGuestAmount)
        assertEquals(3, tickets().size)

        eventService.update(owner, event.id, request.copy(registration = RegistrationTestData.updateRequest(3)))
        assertEquals(3, registrationService.get(registration.id)!!.maxGuestAmount)
        book(guest, 1)
        eventService.update(owner, event.id, request)
        assertEquals(1, tickets().size)
    }

    @Test
    fun fullEventRefusesWithoutWaitingList() {
        book(guest, 2)
        book(other, 1)
        settingsService.set(registration, TicketSettings(waitingList = false))
        val late = accountStorage.create(AccountTestData.accountRequest(externalId = "ticket-late-${System.nanoTime()}"))

        assertThrows(InvalidRequestException::class.java) { book(late, 2) }
        assertThrows(InvalidRequestException::class.java) { book(guest, 4) }
        assertEquals(3, tickets().size)
        assertEquals(2, registrationService.getParticipants(registration.id).size)

        assertEquals(ParticipateStatus.ACCEPTED, book(late, 1).status)
        assertEquals(4, tickets().size)
    }

    @Test
    fun cancelingEndsWithTheDeadline() {
        settingsService.set(registration, TicketSettings(cancelMinutes = 120))
        book(guest, 3)
        remaining(120)
        book(guest, 2)
        remaining(119)
        assertThrows(InvalidRequestException::class.java) { book(guest, 1) }
        assertThrows(InvalidRequestException::class.java) { book(guest, 0) }
        assertThrows(InvalidRequestException::class.java) { registrationService.removeParticipant(guest, registration.id, guest) }
        assertEquals(2, tickets().size)
        assertEquals(ParticipateStatus.WAITING_LIST, book(other, 4).status)
        registrationService.removeParticipant(other, registration.id, other)

        registrationService.removeParticipant(owner, registration.id, guest)
        assertEquals(2, tickets(TicketStatus.REVOKED).size)
    }

    @Test
    fun cancelingCanBeForbidden() {
        settingsService.set(registration, TicketSettings(cancelMinutes = null))
        book(guest, 1)
        assertThrows(InvalidRequestException::class.java) { registrationService.removeParticipant(guest, registration.id, guest) }

        configure(4, ticketsEnabled = false)
        registrationService.removeParticipant(guest, registration.id, guest)
        assertTrue(registrationService.getParticipants(registration.id).isEmpty())
    }

    @Test
    fun settingsAreStored() {
        assertEquals(TicketSettings(true, 0, null), settingsService.get(registration))
        val settings = TicketSettings(false, null, 30, 4)
        settingsService.set(registration, TicketSettings(true, 60, 15))
        settingsService.set(registration, settings)
        assertEquals(settings, settingsService.get(registration))
        assertThrows(InvalidRequestException::class.java) { settingsService.set(registration, TicketSettings(cancelMinutes = -1)) }
        assertThrows(InvalidRequestException::class.java) { settingsService.set(registration, TicketSettings(admissionMinutes = -1)) }
        listOf(0, 11).forEach { assertThrows(InvalidRequestException::class.java) { settingsService.set(registration, TicketSettings(maxPerRegistration = it)) } }
    }

    @Test
    fun guestsBookUpToTheLimit() {
        registration = configure(12)
        settingsService.set(registration, TicketSettings(maxPerRegistration = 4))
        assertThrows(InvalidRequestException::class.java) { book(guest, 5) }
        assertTrue(registrationService.getParticipants(registration.id).isEmpty())
        assertEquals(ParticipateStatus.ACCEPTED, book(guest, 4).status)
        assertThrows(InvalidRequestException::class.java) { book(guest, 5) }
        assertEquals(ParticipateStatus.ACCEPTED, book(other, 6, owner).status)
        assertEquals(10, tickets().size)
    }

    @Test
    fun namesAreTakenFromTheBooking() {
        fun request(vararg names: String) = ParticipantTestData.participateRequest(3, names = names.toList())
        listOf(request("a", "b", "c", "d"), request("<b>")).forEach {
            assertThrows(InvalidRequestException::class.java) { registrationService.addParticipant(guest, registration.id, guest, it) }
        }
        assertTrue(registrationService.getParticipants(registration.id).isEmpty())
        val participant = registrationService.addParticipant(guest, registration.id, guest, request("", " Mia Muster "))!!.participant!!
        assertEquals(listOf(participant.author.getTitle(), "Mia Muster", ""), tickets().map { it.name })
    }

    @Test
    fun ticketsAreAnnouncedWhenMovingUp() {
        val announced = mutableListOf<Long>()
        val listener = object : RegistrationChangeListener {
            override fun handleCreated(actor: Account, obj: Registration) {}
            override fun handleUpdated(actor: Account, obj: Registration) {}
            override fun handleDeleted(actor: Account, obj: Registration) {}
            override fun participantCreated(actor: Account, registration: Registration, participant: Participant, status: ParticipateStatus) {}
            override fun participantChanged(actor: Account, registration: Registration, participant: Participant, status: ParticipateStatus) {}
            override fun participantRemoved(actor: Account, registration: Registration, participant: Participant, cancel: ParticipantCancelRequest?) {}
            override fun ticketsIssued(actor: Account, registration: Registration, participant: Participant) { announced.add(participant.author.id) }
        }
        registrationService.register(listener)
        book(guest, 4)
        book(other, 2)
        assertTrue(announced.isEmpty())
        registrationService.removeParticipant(guest, registration.id, guest)
        assertEquals(listOf(other.id), announced)
        registrationService.unregister(listener)
    }

    @Test
    fun guestsConfirmThePrivacyNoticeOnce() {
        fun confirmed(account: Account) = participantRepository.findByRegistrationIdAndAccountId(registration.id, account.id)!!.privacyConfirmed
        fun request(size: Long, confirmed: Boolean) = ParticipantTestData.participateRequest(size, privacyConfirmed = confirmed)
        val now = provider.now().truncatedTo(ChronoUnit.SECONDS)
        every { provider.now() } returns now

        assertThrows(InvalidRequestException::class.java) { registrationService.addParticipant(guest, registration.id, guest, request(1, false)) }
        assertTrue(registrationService.getParticipants(registration.id).isEmpty())
        registrationService.addParticipant(guest, registration.id, guest, request(1, true))
        assertEquals(now, confirmed(guest))

        every { provider.now() } returns now.plusHours(1)
        registrationService.changeParticipant(guest, registration.id, guest, request(2, false))
        assertEquals(now, confirmed(guest))

        registrationService.addParticipant(owner, registration.id, other, request(1, true))
        assertNull(confirmed(other))
    }

    @Test
    fun lowerLimitKeepsExistingTickets() {
        val participant = book(guest, 4).participant!!
        settingsService.set(registration, TicketSettings(maxPerRegistration = 2))
        assertEquals(4, tickets().size)
        assertEquals(ParticipateStatus.ACCEPTED, book(guest, 4).status)
        assertEquals(ParticipateStatus.ACCEPTED, book(guest, 3).status)
        assertThrows(InvalidRequestException::class.java) { book(guest, 4) }
        registrationService.changeParticipant(owner, registration.id, participant.id, ParticipantTestData.participateRequest(4))
        assertEquals(4, tickets().size)
    }

    @Test
    fun limitOnlyAppliesToTickets() {
        settingsService.set(registration, TicketSettings(maxPerRegistration = 2))
        registration = configure(4, ticketsEnabled = false)
        assertEquals(ParticipateStatus.ACCEPTED, book(guest, 3).status)
    }

    @Test
    fun settingsAreSavedWithTheEvent() {
        val settings = TicketSettings(waitingList = false, cancelMinutes = null, admissionMinutes = 30)
        fun request(title: String, settings: TicketSettings?) =
            EventTestData.createRequest(title = title, location = null, registration = RegistrationTestData.updateRequest(4).copy(ticketSettings = settings))

        val created = eventService.create(owner, request("Konzert", settings))
        fun stored() = registrationService.findInfoByEvent(created)!!.ticketSettings
        assertEquals(settings, stored())

        eventService.update(owner, created.id, request("Konzert", null))
        assertEquals(settings, stored())

        assertThrows(InvalidRequestException::class.java) { eventService.update(owner, created.id, request("Anders", TicketSettings(admissionMinutes = -1))) }
        assertEquals("Konzert", eventService.get(created.id)!!.title)
        assertEquals(settings, stored())

        eventService.update(owner, created.id, request("Konzert", TicketSettings()))
        assertEquals(TicketSettings(), stored())
    }

    @Test
    fun ownTicketsAreCountedPerEvent() {
        val second = EventTestData.create(eventService, owner, EventTestData.createRequest(location = null, registration = RegistrationTestData.updateRequest(1)))
        val secondId = registrationService.findByEvent(second)!!.id
        book(guest, 3)
        book(other, 1)
        registrationService.returnTicket(guest, registration.id, tickets().first().id)
        registrationService.addParticipant(guest, secondId, guest, ParticipantTestData.participateRequest(1))
        registrationService.addParticipant(other, secondId, other, ParticipantTestData.participateRequest(1))

        val ids = setOf(event.id, second.id)
        assertEquals(mapOf(event.id to 2, second.id to 1), service.countOwn(guest, ids))
        assertEquals(mapOf(event.id to 1), service.countOwn(other, ids))
        assertEquals(mapOf(second.id to 1), service.countOwn(guest, setOf(second.id)))
        assertTrue(service.countOwn(owner, ids).isEmpty())
        assertTrue(service.countOwn(guest, emptySet()).isEmpty())
    }

    @Test
    fun parallelSyncCreatesNoDuplicates() {
        configure(4, ticketsEnabled = false)
        book(guest, 2)
        book(other, 2)
        val enabled = registration.copy(ticketsEnabled = true)
        val executor = Executors.newFixedThreadPool(4)
        try {
            executor.invokeAll(List(8) { Callable { service.sync(owner, enabled) } }).forEach { it.get() }
        } finally {
            executor.shutdown()
        }
        assertEquals(listOf(1, 2, 3, 4), tickets().map { it.code.takeLast(4).toInt() })
    }

    @Test
    fun ticketsAreDeletedWithTheEvent() {
        book(guest, 2)
        settingsService.set(registration, TicketSettings(waitingList = false))
        eventService.delete(owner, event.id)
        assertNull(eventService.get(event.id))
        assertTrue(service.get(registration).isEmpty())
        assertNotEquals(false, settingsService.get(registration).waitingList)
    }
}
