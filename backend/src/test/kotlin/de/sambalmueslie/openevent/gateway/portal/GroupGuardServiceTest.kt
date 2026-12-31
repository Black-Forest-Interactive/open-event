package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.address.api.AddressChangeRequest
import de.sambalmueslie.openevent.core.base.announcement.AnnouncementCrudService
import de.sambalmueslie.openevent.core.base.announcement.api.AnnouncementChangeRequest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelType
import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.gateway.portal.group.GroupEventGuardService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberSharingRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.ProfileStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.ProfileChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.group.GroupGuardService as BackofficeGroupGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupGuardService
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.EventTestData
import io.micronaut.data.model.Pageable
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import io.micronaut.security.authentication.Authentication

@MicronautTest
class GroupGuardServiceTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var profileStorage: ProfileStorage

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var addressService: AddressCrudService

    @Inject
    lateinit var announcementService: AnnouncementCrudService

    @Inject
    lateinit var activityService: ActivityCrudService

    @Inject
    lateinit var eventService: EventCrudService

    @Inject
    lateinit var referenceService: ReferenceCrudService

    @Inject
    lateinit var backofficeGuard: BackofficeGroupGuardService

    @Inject
    lateinit var guard: GroupGuardService

    @Inject
    lateinit var eventGuard: GroupEventGuardService

    @Inject
    lateinit var moduleService: ModuleService

    private val leader = getAuthentication("leader@test.de", "leader-id", true, "group.read")
    private val user = getAuthentication("user@test.de", "user-id", true, "group.read")

    private fun createAccount(externalId: String): Account = accountStorage.create(AccountChangeRequest(externalId, "", externalId))

    private fun request(status: GroupStatus): GroupChangeRequest {
        val area = areaService.create(accountStorage.findByExternalId("leader-id")!!, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        return GroupChangeRequest(GroupType.HOME, "title", "short", "long", status, area.id, emptySet(), emptySet(), emptyMap())
    }

    private fun setup() {
        createAccount("leader-id")
        createAccount("user-id")
    }

    @Test
    fun permissionIsRequired() {
        assertThrows<InsufficientPermissionsException> { guard.getAll(getAuthentication("x@test.de", "event.read"), Pageable.from(0)) }
    }

    @Test
    fun draftIsOnlyVisibleForModerators() {
        setup()
        val draft = guard.create(leader, request(GroupStatus.DRAFT))
        val active = guard.create(leader, request(GroupStatus.ACTIVE))

        assertEquals(listOf(active), guard.getAll(user, Pageable.from(0)).content.map { it.group })
        assertEquals(setOf(draft, active), guard.getOwn(leader).map { it.group }.toSet())
        assertNull(guard.get(user, draft.id))
        assertNull(guard.join(user, draft.id, MemberJoinRequest("", false, false)))
        assertTrue(guard.get(leader, draft.id)!!.canEdit)
        assertFalse(guard.get(user, active.id)!!.canEdit)
    }

    @Test
    fun onlyModeratorsCanChange() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val schedule = ScheduleChangeRequest(timestamp, timestamp.plusHours(2), ScheduleFrequency.WEEKLY)
        val channel = ChannelChangeRequest(ChannelType.SIGNAL, "chat", "https://signal.group/#abc")

        assertThrows<IllegalAccessException> { guard.update(user, group.id, request(GroupStatus.ENDED)) }
        assertThrows<IllegalAccessException> { guard.delete(user, group.id) }
        assertThrows<IllegalAccessException> { guard.addSchedule(user, group.id, schedule) }
        assertThrows<IllegalAccessException> { guard.addChannel(user, group.id, channel) }

        val other = guard.create(user, request(GroupStatus.ACTIVE))
        val created = guard.addSchedule(leader, group.id, schedule)!!
        assertEquals(listOf(created), guard.get(user, group.id)!!.schedules)
        assertNull(guard.updateSchedule(user, other.id, created.id, schedule))
        assertNull(guard.removeSchedule(user, other.id, created.id))
        assertFalse(guard.get(user, group.id)!!.hasChannels)
        val chat = guard.addChannel(leader, group.id, channel)!!
        assertTrue(guard.get(user, group.id)!!.hasChannels)
        assertThrows<IllegalAccessException> { guard.getChannels(user, group.id) }
        assertNull(guard.updateChannel(user, other.id, chat.id, channel))
        assertNull(guard.removeChannel(user, other.id, chat.id))
        assertEquals(listOf(chat), guard.getChannels(leader, group.id))
    }

    @Test
    fun memberDataIsOnlyVisibleAsShared() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        assertThrows<IllegalAccessException> { guard.getMembers(user, group.id) }

        val member = guard.join(user, group.id, MemberJoinRequest("secret", false, false))!!
        assertEquals(MemberStatus.REQUESTED, member.status)
        assertThrows<IllegalAccessException> { guard.getMembers(user, group.id) }
        assertThrows<IllegalAccessException> { guard.confirmMember(user, group.id, member.id) }
        assertEquals("secret", guard.getMembers(leader, group.id).first { it.id == member.id }.note)

        guard.confirmMember(leader, group.id, member.id)
        assertEquals(2, guard.get(user, group.id)!!.memberCount)
        assertEquals(2, guard.getMembers(user, group.id).size)
        assertTrue(guard.getMembers(user, group.id).filter { it.id != member.id }.all { it.account.email.isEmpty() && it.phone.isEmpty() })

        assertThrows<InvalidRequestException> { guard.leave(leader, group.id) }
        guard.leave(user, group.id)
        assertEquals(1, guard.get(user, group.id)!!.memberCount)
    }

    @Test
    fun everyMemberCanOfferTheOwnAddressAsMeetingPlace() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val account = accountStorage.findByExternalId("user-id")!!
        val address = addressService.create(account, account, AddressChangeRequest("Lindenstraße", "5", "70173", "Stuttgart", "Deutschland", "", 48.7, 9.1))
        val member = guard.join(user, group.id, MemberJoinRequest("", false, false, address.id))!!
        assertNull(guard.getMembers(leader, group.id).first { it.id == member.id }.meetingPlace)

        guard.confirmMember(leader, group.id, member.id)
        assertEquals("Lindenstraße", guard.getMembers(leader, group.id).first { it.id == member.id }.meetingPlace?.street)

        assertThrows<InvalidRequestException> { guard.setAddress(leader, group.id, address.id) }

        guard.setAddress(user, group.id, null)
        assertNull(guard.getMembers(leader, group.id).first { it.id == member.id }.meetingPlace)

        guard.setAddress(user, group.id, address.id)
        addressService.delete(account, address.id)
        assertNull(guard.getMembers(leader, group.id).first { it.id == member.id }.meetingPlace)
    }

    private fun unreadTypes(externalId: String) =
        activityService.getUnreadInfosForAccount(accountStorage.findByExternalId(externalId)!!).map { it.activity.type }

    @Test
    fun requestsAndDecisionsAreReported() {
        setup()
        createAccount("third-id")
        val third = getAuthentication("third@test.de", "third-id", true, "group.read")
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val join = MemberJoinRequest("hello", false, false)

        val member = guard.join(user, group.id, join)!!
        guard.join(user, group.id, join.copy(note = "changed"))
        assertEquals(listOf("group.member.requested"), unreadTypes("leader-id"))
        assertEquals(emptyList<String>(), unreadTypes("user-id"))
        guard.confirmMember(leader, group.id, member.id)
        assertEquals(listOf("group.member.confirmed"), unreadTypes("user-id"))

        val rejected = guard.join(third, group.id, join)!!
        assertEquals(2, unreadTypes("leader-id").size)
        assertEquals(1, unreadTypes("user-id").size)
        guard.rejectMember(leader, group.id, rejected.id)
        assertEquals(listOf("group.member.rejected"), unreadTypes("third-id"))

        guard.join(third, group.id, join)
        guard.leave(third, group.id)
        guard.delete(leader, group.id)
        assertEquals(1, unreadTypes("third-id").size)
        assertEquals(1, unreadTypes("user-id").size)
    }

    @Test
    fun announcementsReachOnlyTheMembers() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val other = guard.create(user, request(GroupStatus.ACTIVE))
        val news = AnnouncementChangeRequest("news", "content")
        val account = accountStorage.findByExternalId("user-id")!!
        val member = guard.join(user, group.id, MemberJoinRequest("", false, false))!!

        guard.addAnnouncement(leader, group.id, AnnouncementChangeRequest("before", ""))
        assertThrows<IllegalAccessException> { guard.getAnnouncements(user, group.id, Pageable.from(0)) }
        assertEquals(0, activityService.countUnreadForAccount(account))

        guard.confirmMember(leader, group.id, member.id)
        assertThrows<IllegalAccessException> { guard.addAnnouncement(user, group.id, news) }
        guard.setMemberRole(leader, group.id, member.id, MemberRole.HOST)
        assertThrows<IllegalAccessException> { guard.addAnnouncement(user, group.id, news) }
        assertEquals(listOf(false, true), listOf(user, leader).map { guard.get(it, group.id)!!.canWriteAnnouncements })
        val created = guard.addAnnouncement(leader, group.id, news)!!

        assertEquals(listOf("news", "before"), guard.getAnnouncements(user, group.id, Pageable.from(0)).content.map { it.subject })
        val activity = activityService.getUnreadInfosForAccount(account).map { it.activity }.single { it.type == "group.announcement.added" }
        assertEquals(group.id, activity.referenceId)
        assertEquals(listOf("group.member.requested"), unreadTypes("leader-id"))

        assertNull(guard.removeAnnouncement(user, other.id, created.id))
        assertThrows<IllegalAccessException> { guard.removeAnnouncement(user, group.id, created.id) }
        guard.removeAnnouncement(leader, group.id, created.id)
        val remaining = guard.getAnnouncements(leader, group.id, Pageable.from(0)).content.single()
        assertEquals("before", remaining.subject)

        guard.delete(leader, group.id)
        assertNull(announcementService.get(remaining.id))
    }

    @Test
    fun membersSeeTheUpcomingEventsOfTheMembers() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val account = accountStorage.findByExternalId("user-id")!!
        val start = timestamp.plusDays(1)
        fun create(title: String, days: Long, status: EventStatus = EventStatus.ACTIVE, published: Boolean = true) = eventService.create(
            account,
            EventTestData.createRequest(start.plusDays(days), start.plusDays(days).plusHours(2), title, status = status, published = published, location = null)
        )
        create("second", 5)
        create("first", 1)
        create("past", -10)
        create("hidden", 2, published = false)
        create("canceled", 2, status = EventStatus.CANCELED)

        val member = guard.join(user, group.id, MemberJoinRequest("", false, false))!!
        assertTrue(guard.getEvents(leader, group.id, Pageable.from(0)).content.isEmpty())
        assertTrue(guard.getEvents(user, group.id, Pageable.from(0)).content.isEmpty())

        guard.confirmMember(leader, group.id, member.id)
        assertEquals(listOf("first", "second"), guard.getEvents(leader, group.id, Pageable.from(0)).content.map { it.title })
        val page = guard.getEvents(leader, group.id, Pageable.from(0, 1))
        assertEquals(listOf("first"), page.content.map { it.title })
        assertEquals(2, page.totalSize)

        moduleService.setEnabled("event", false)
        assertTrue(guard.getEvents(leader, group.id, Pageable.from(0)).content.isEmpty())
        moduleService.setEnabled("event", true)
        assertEquals(2, guard.getEvents(leader, group.id, Pageable.from(0)).totalSize)

        guard.leave(user, group.id)
        assertTrue(guard.getEvents(leader, group.id, Pageable.from(0)).content.isEmpty())
    }

    private fun createHosted(auth: Authentication, title: String): Event {
        val account = accountStorage.findByExternalId(auth.attributes["sub"].toString())!!
        val start = timestamp.plusDays(1)
        return eventService.create(account, EventTestData.createRequest(start, start.plusHours(2), title, status = EventStatus.ACTIVE, published = true, location = null))
    }

    @Test
    fun eventsCanBePublishedForAGroup() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val event = createHosted(leader, "hosted")
        assertEquals(listOf(group.id), eventGuard.getOptions(leader).map { it.id })
        assertTrue(eventGuard.getOptions(user).isEmpty())
        assertNull(eventGuard.getHost(user, event.id)!!.host)
        assertTrue(guard.getEvents(user, group.id, Pageable.from(0)).content.isEmpty())

        assertThrows<IllegalAccessException> { eventGuard.setHost(user, event.id, group.id) }
        val foreign = createHosted(user, "foreign")
        assertThrows<IllegalAccessException> { eventGuard.setHost(user, foreign.id, group.id) }
        assertThrows<InvalidRequestException> { eventGuard.setHost(leader, event.id, -1) }

        assertEquals(group.id, eventGuard.setHost(leader, event.id, group.id)!!.host?.id)
        assertEquals(group.title to true, eventGuard.getHost(user, event.id)!!.host?.let { it.title to it.readable })
        assertEquals(listOf("hosted"), guard.getEvents(user, group.id, Pageable.from(0)).content.map { it.title })
        assertEquals(1, guard.getEvents(leader, group.id, Pageable.from(0)).totalSize)

        assertNull(eventGuard.clearHost(leader, event.id)!!.host)
        assertTrue(guard.getEvents(user, group.id, Pageable.from(0)).content.isEmpty())
        eventGuard.setHost(leader, event.id, group.id)
        eventService.delete(accountStorage.findByExternalId(leader.attributes["sub"].toString())!!, event.id)
        assertEquals(0, guard.getEvents(leader, group.id, Pageable.from(0)).totalSize)
        guard.delete(leader, group.id)
    }

    @Test
    fun requestsDependOnTheAvailability() {
        setup()
        createAccount("third-id")
        val third = getAuthentication("third@test.de", "third-id", true, "group.read")
        val join = MemberJoinRequest("", false, false)
        val unlimited = request(GroupStatus.ACTIVE)
        assertThrows<InvalidRequestException> { guard.create(leader, unlimited.copy(maxMembers = 0)) }

        val group = guard.create(leader, unlimited)
        assertEquals(GroupAvailability.OPEN, guard.get(user, group.id)!!.availability)
        assertNull(guard.get(user, group.id)!!.freeSeats)

        guard.update(leader, group.id, unlimited.copy(openForRequests = false))
        assertEquals(GroupAvailability.CLOSED, guard.get(user, group.id)!!.availability)
        assertThrows<InvalidRequestException> { guard.join(user, group.id, join) }

        guard.update(leader, group.id, unlimited.copy(maxMembers = 2))
        assertEquals(1, guard.get(user, group.id)!!.freeSeats)
        val member = guard.join(user, group.id, join)!!
        val waiting = guard.join(third, group.id, join)!!
        guard.confirmMember(leader, group.id, member.id)
        assertEquals(GroupAvailability.FULL, guard.get(third, group.id)!!.availability)
        assertEquals("still interested", guard.join(third, group.id, join.copy(note = "still interested"))!!.note)

        guard.leave(third, group.id)
        assertThrows<InvalidRequestException> { guard.join(third, group.id, join) }
        assertThrows<InvalidRequestException> { guard.confirmMember(leader, group.id, waiting.id) }

        guard.leave(user, group.id)
        assertEquals(GroupAvailability.OPEN, guard.get(third, group.id)!!.availability)
    }

    @Test
    fun leadersAssignRoles() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val member = guard.join(user, group.id, MemberJoinRequest("", false, false))!!
        val own = guard.get(leader, group.id)!!.membership!!
        assertThrows<InvalidRequestException> { guard.setMemberRole(leader, group.id, member.id, MemberRole.HOST) }
        guard.confirmMember(leader, group.id, member.id)

        val info = guard.get(leader, group.id)!!
        assertEquals(listOf(true, true, false, false), listOf(info.canEdit, info.canDelete, info.canJoin, info.canLeave))
        assertEquals(mapOf(own.id to false, member.id to true), guard.getMembers(leader, group.id).associate { it.id to it.canChangeRole })
        assertEquals(listOf(false, false), guard.getMembers(user, group.id).map { it.canChangeRole })
        assertThrows<InvalidRequestException> { guard.setMemberRole(leader, group.id, own.id, MemberRole.MEMBER) }
        assertThrows<IllegalAccessException> { guard.setMemberRole(user, group.id, member.id, MemberRole.LEADER) }

        guard.setMemberRole(leader, group.id, member.id, MemberRole.HOST)
        assertThrows<IllegalAccessException> { guard.setMemberRole(user, group.id, member.id, MemberRole.LEADER) }
        val hostInfo = guard.get(user, group.id)!!
        assertEquals(listOf(true, false, false, true), listOf(hostInfo.canEdit, hostInfo.canDelete, hostInfo.canJoin, hostInfo.canLeave))
        assertEquals(listOf(false, false), guard.getMembers(user, group.id).map { it.canChangeRole })

        guard.setMemberRole(leader, group.id, member.id, MemberRole.LEADER)
        guard.setMemberRole(user, group.id, own.id, MemberRole.MEMBER)
        val handedOver = guard.get(leader, group.id)!!
        assertEquals(listOf(false, false, false, true), listOf(handedOver.canEdit, handedOver.canDelete, handedOver.canJoin, handedOver.canLeave))
    }

    @Test
    fun responsibilitiesAreManagedInTheBackofficeAndAssignedInTheGroup() {
        setup()
        createAccount("admin-id")
        val admin = getAuthentication("admin@test.de", "admin-id", true, "group.admin")
        assertThrows<InsufficientPermissionsException> { backofficeGuard.createResponsibility(leader, ResponsibilityChangeRequest("worship")) }
        assertThrows<InvalidRequestException> { backofficeGuard.createResponsibility(admin, ResponsibilityChangeRequest(" ")) }
        val worship = backofficeGuard.createResponsibility(admin, ResponsibilityChangeRequest("worship"))
        val food = backofficeGuard.createResponsibility(admin, ResponsibilityChangeRequest("food"))

        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val member = guard.join(user, group.id, MemberJoinRequest("", false, false))!!
        guard.confirmMember(leader, group.id, member.id)
        assertThrows<IllegalAccessException> { guard.setMemberResponsibilities(user, group.id, member.id, setOf(worship.id)) }
        assertThrows<InvalidRequestException> { guard.setMemberResponsibilities(leader, group.id, member.id, setOf(-1)) }

        fun assigned() = guard.getMembers(user, group.id).single { it.id == member.id }.responsibilities.map { it.name }
        guard.setMemberResponsibilities(leader, group.id, member.id, setOf(worship.id, food.id))
        assertEquals(listOf("food", "worship"), assigned())
        assertEquals(listOf(false, false), guard.getMembers(user, group.id).map { it.canChangeResponsibilities })

        guard.setMemberRole(leader, group.id, member.id, MemberRole.HOST)
        assertEquals(listOf(true, true), guard.getMembers(user, group.id).map { it.canChangeResponsibilities })
        guard.setMemberResponsibilities(user, group.id, member.id, setOf(worship.id))
        assertEquals(listOf("worship"), assigned())

        backofficeGuard.deleteResponsibility(admin, worship.id)
        assertEquals(emptyList<String>(), assigned())
        guard.setMemberResponsibilities(user, group.id, member.id, setOf(food.id))
        guard.leave(user, group.id)
        backofficeGuard.deleteResponsibility(admin, food.id)
    }

    @Test
    fun leadersChangeReferencesForTheMembers() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val other = guard.create(leader, request(GroupStatus.ACTIVE))
        val plan = ReferenceChangeRequest("plan", "https://example.com/plan")
        val reference = guard.addReference(leader, group.id, plan)!!
        val member = guard.join(user, group.id, MemberJoinRequest("", false, false))!!
        assertTrue(guard.getReferences(user, group.id).isEmpty())
        assertTrue(guard.setReferencePublished(leader, group.id, reference.id, true)!!.published)
        assertEquals(listOf(reference.id to true), guard.getReferences(user, group.id).map { it.id to it.published })
        assertThrows<IllegalAccessException> { guard.setReferencePublished(user, group.id, reference.id, false) }
        assertNull(guard.setReferencePublished(leader, other.id, reference.id, true))
        guard.setReferencePublished(leader, group.id, reference.id, false)
        assertTrue(guard.getReferences(user, group.id).isEmpty())

        guard.confirmMember(leader, group.id, member.id)
        guard.setMemberRole(leader, group.id, member.id, MemberRole.HOST)
        assertEquals(listOf(reference.id), guard.getReferences(user, group.id).map { it.id })
        assertThrows<IllegalAccessException> { guard.addReference(user, group.id, plan) }
        assertThrows<IllegalAccessException> { guard.updateReference(user, group.id, reference.id, plan) }
        assertThrows<IllegalAccessException> { guard.removeReference(user, group.id, reference.id) }
        assertEquals(listOf(false, true), listOf(user, leader).map { guard.get(it, group.id)!!.canChangeReferences })

        assertNull(guard.updateReference(leader, other.id, reference.id, plan))
        assertNull(guard.removeReference(leader, other.id, reference.id))
        guard.updateReference(leader, group.id, reference.id, plan.copy(title = "new"))
        assertEquals(listOf("new"), guard.getReferences(user, group.id).map { it.title })
        guard.removeReference(leader, group.id, reference.id)
        assertTrue(guard.getReferences(user, group.id).isEmpty())

        val remaining = guard.addReference(leader, group.id, plan)!!
        guard.delete(leader, group.id)
        assertNull(referenceService.get(remaining.id))
    }

    @Test
    fun leadersSortReferences() {
        setup()
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val other = guard.create(leader, request(GroupStatus.ACTIVE))
        val (plan, list, chat) = listOf("plan", "list", "chat").map {
            guard.addReference(leader, group.id, ReferenceChangeRequest(it, "https://example.com/$it", "Material", "all about $it"))!!
        }
        val foreign = guard.addReference(leader, other.id, ReferenceChangeRequest("foreign", "https://example.com"))!!
        assertEquals("Material" to "all about plan", plan.section to plan.description)
        fun titles() = guard.getReferences(leader, group.id).map { it.title }
        assertEquals(listOf("plan", "list", "chat"), titles())

        assertEquals(listOf(chat, plan, list).map { it.id }, guard.sortReferences(leader, group.id, listOf(chat.id, plan.id, list.id))?.map { it.id })
        assertEquals(listOf("chat", "plan", "list"), titles())
        listOf(listOf(chat.id, plan.id), listOf(chat.id, plan.id, plan.id), listOf(chat.id, plan.id, list.id, foreign.id))
            .forEach { assertThrows<InvalidRequestException> { guard.sortReferences(leader, group.id, it) } }
        guard.confirmMember(leader, group.id, guard.join(user, group.id, MemberJoinRequest("", false, false))!!.id)
        assertThrows<IllegalAccessException> { guard.sortReferences(user, group.id, listOf(plan.id, list.id, chat.id)) }

        guard.removeReference(leader, group.id, plan.id)
        guard.addReference(leader, group.id, ReferenceChangeRequest("new", "https://example.com/new"))
        assertEquals(listOf("chat", "list", "new"), titles())
    }

    @Test
    fun birthdayIsOnlyVisibleWhenShared() {
        setup()
        val account = accountStorage.findByExternalId("user-id")!!
        profileStorage.create(ProfileChangeRequest(phone = "123", firstName = "", lastName = "", dateOfBirth = LocalDate.of(1984, 2, 29), language = "de"), account)
        val group = guard.create(leader, request(GroupStatus.ACTIVE))
        val member = guard.join(user, group.id, MemberJoinRequest("", false, false))!!
        guard.confirmMember(leader, group.id, member.id)

        fun info(auth: Authentication) = guard.getMembers(auth, group.id).single { it.id == member.id }
        assertNull(info(leader).birthday)
        assertEquals(LocalDate.of(2000, 2, 29), info(user).birthday)
        assertEquals(member.created, info(leader).joined)

        guard.updateSharing(user, group.id, MemberSharingRequest(false, false, true))
        assertEquals(LocalDate.of(2000, 2, 29), info(leader).birthday)
        assertEquals("", info(leader).phone)
        guard.setMemberRole(leader, group.id, member.id, MemberRole.HOST)
        assertEquals(LocalDate.of(2000, 2, 29), info(leader).birthday)
    }
}
