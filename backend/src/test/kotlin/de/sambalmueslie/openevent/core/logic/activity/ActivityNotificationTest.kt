package de.sambalmueslie.openevent.core.logic.activity

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.EventTestData
import de.sambalmueslie.openevent.testdata.ParticipantTestData
import io.micronaut.data.model.Pageable
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Who gets which entry on the notifications page. */
@MicronautTest
class ActivityNotificationTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var eventService: EventCrudService

    @Inject
    lateinit var registrationService: RegistrationCrudService

    @Inject
    lateinit var service: ActivityCrudService

    @Inject
    lateinit var moduleService: ModuleService

    @AfterEach
    fun enableModules() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
    }

    private fun account(id: String): Account = accountStorage.create(AccountTestData.accountRequest(name = id, externalId = id))
    private fun createEvent(owner: Account): Event = EventTestData.create(eventService, owner, EventTestData.createRequest(location = null))
    private fun join(event: Event, guest: Account) {
        val registration = registrationService.findByEvent(event)!!
        registrationService.addParticipant(guest, registration.id, guest, ParticipantTestData.participateRequest(1))
    }

    private fun types(account: Account) = service.getUnreadInfosForAccount(account).map { it.activity.type }

    @Test
    fun newEventNotifiesNobody() {
        val owner = account("owner")
        val other = account("other")

        createEvent(owner)

        assertEquals(emptyList<String>(), types(owner))
        assertEquals(emptyList<String>(), types(other))
    }

    @Test
    fun registrationNotifiesOnlyTheOrganizer() {
        val owner = account("owner")
        val first = account("first")
        val second = account("second")
        val event = createEvent(owner)

        join(event, first)
        join(event, second)
        val registration = registrationService.findByEvent(event)!!
        registrationService.removeParticipant(second, registration.id, second)

        assertEquals(
            listOf("registration.participant.accepted", "registration.participant.accepted", "registration.participant.declined"),
            types(owner).sorted()
        )
        assertEquals(event.id, service.getUnreadInfosForAccount(owner).first().activity.referenceId)
        assertEquals(emptyList<String>(), types(first))
        assertEquals(emptyList<String>(), types(second))
    }

    @Test
    fun changeAndCancelNotifyTheParticipants() {
        val owner = account("owner")
        val guest = account("guest")
        val other = account("other")
        val event = createEvent(owner)
        join(event, guest)
        service.markReadAll(owner)

        eventService.update(owner, event.id, EventTestData.createRequest(title = "new", location = null))
        eventService.setFeatured(owner, event.id, PatchRequest(true))
        eventService.cancel(owner, event.id, "rain")

        assertEquals(listOf("event.canceled", "event.changed"), types(guest).sorted())
        assertEquals(2, service.countUnreadForAccount(guest))
        assertEquals(emptyList<String>(), types(owner))
        assertEquals(emptyList<String>(), types(other))
    }

    @Test
    fun disabledModuleIsHiddenAndCreatesNoActivities() {
        val owner = account("owner")
        val event = createEvent(owner)
        join(event, account("first"))
        assertEquals(listOf("registration.participant.accepted"), types(owner))

        moduleService.setEnabled("event", false)
        join(event, account("second"))
        assertEquals(emptyList<String>(), types(owner))
        assertEquals(0, service.countUnreadForAccount(owner))
        assertEquals(0, service.getRecentInfosForAccount(owner, Pageable.from(0)).totalSize)
        assertEquals(0, service.getUnreadForAccount(owner, timestamp.minusDays(1), Pageable.from(0)).totalSize)
        assertEquals(1, service.getRecentForAccount(owner, Pageable.from(0)).totalSize)

        moduleService.setEnabled("event", true)
        moduleService.setEnabled("group", false)
        assertEquals(listOf("registration.participant.accepted"), types(owner))
        assertEquals(1, service.countUnreadForAccount(owner))
        assertEquals(1, service.getRecentInfosForAccount(owner, Pageable.from(0)).totalSize)
        assertEquals(1, service.getUnreadForAccount(owner, timestamp.minusDays(1), Pageable.from(0)).totalSize)
    }

    @Test
    fun endedEventNotifiesNobody() {
        val owner = account("owner")
        val guest = account("guest")
        val event = createEvent(owner)
        join(event, guest)

        eventService.setStatus(owner, event.id, EventStatus.ENDED)

        assertEquals(emptyList<String>(), types(guest))
    }

    @Test
    fun accountWithActivitiesCanBeDeleted() {
        val owner = account("owner")
        val guest = account("guest")
        val event = createEvent(owner)
        // registered by the organizer: an account that acted itself is kept by its history entries
        val registration = registrationService.findByEvent(event)!!
        registrationService.addParticipant(owner, registration.id, guest, ParticipantTestData.participateRequest(1))
        eventService.update(owner, event.id, EventTestData.createRequest(title = "new", location = null))
        assertEquals(1, service.countUnreadForAccount(guest))
        // a current participant cannot be deleted
        registrationService.removeParticipant(owner, registration.id, guest)

        accountStorage.delete(guest.id)

        assertNull(accountStorage.get(guest.id))
    }
}
