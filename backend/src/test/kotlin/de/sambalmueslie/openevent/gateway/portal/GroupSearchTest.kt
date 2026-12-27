package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.property.PropertyCrudService
import de.sambalmueslie.openevent.core.base.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.base.property.api.PropertyType
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.group.search.MemberSearchOperator
import de.sambalmueslie.openevent.core.module.group.search.api.DayTime
import de.sambalmueslie.openevent.core.module.group.search.api.GroupPropertyFilter
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.core.module.group.search.api.MemberSearchRequest
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.gateway.backoffice.member.MemberGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupSearchEntryTransfer
import de.sambalmueslie.openevent.integration.getAuthentication
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.DayOfWeek
import java.time.LocalDateTime

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class GroupSearchTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var propertyService: PropertyCrudService

    @Inject
    lateinit var guard: GroupGuardService

    @Inject
    lateinit var memberGuard: MemberGuardService

    @Inject
    lateinit var groupOperator: GroupSearchOperator

    @Inject
    lateinit var memberOperator: MemberSearchOperator

    private val leader = getAuthentication("leader@test.de", "leader-id", true, "group.read")
    private val user = getAuthentication("user@test.de", "user-id", true, "group.read")
    private val admin = getAuthentication("admin@test.de", "admin-id", true, "group.admin")

    private val tuesdayEvening = LocalDateTime.of(2023, 8, 1, 19, 30)
    private val thursdayMorning = LocalDateTime.of(2023, 8, 3, 9, 30)

    private lateinit var actor: Account
    private lateinit var area: Area

    @BeforeEach
    fun setup() {
        groupOperator.rebuild()
        memberOperator.rebuild()
        actor = accountStorage.create(AccountChangeRequest("leader-id", "", "leader-id"))
        accountStorage.create(AccountChangeRequest("user-id", "", "user-id"))
        area = areaService.create(actor, AreaChangeRequest("Weststadt", 48.77, 9.18, 1500), emptyMap())
    }

    private fun createGroup(title: String, status: GroupStatus = GroupStatus.ACTIVE, properties: Map<Long, String> = emptyMap()): Group =
        guard.create(leader, GroupChangeRequest(GroupType.HOME, title, "short", "long", status, area.id, emptySet(), emptySet(), properties))

    private fun addSchedule(group: Group, start: LocalDateTime) =
        guard.addSchedule(leader, group.id, ScheduleChangeRequest(start, start.plusHours(2), ScheduleFrequency.WEEKLY))!!

    private fun search(request: GroupSearchRequest, auth: Authentication = user): List<GroupSearchEntryTransfer> =
        guard.search(auth, request, Pageable.from(0, 20)).result.content

    private fun titles(request: GroupSearchRequest, auth: Authentication = user) = search(request, auth).map { it.title }

    private fun <T> eventually(expected: T, provider: () -> T) {
        repeat(30) {
            if (provider() == expected) return
            Thread.sleep(100)
        }
        assertEquals(expected, provider())
    }

    @Test
    fun findsByTextAndSchedule() {
        val lindenstrasse = createGroup("Hauskreis Lindenstrasse")
        val nord = createGroup("Frauenkreis Nord")
        addSchedule(lindenstrasse, tuesdayEvening)
        addSchedule(nord, thursdayMorning)
        val second = addSchedule(nord, tuesdayEvening.withHour(15))

        eventually(listOf(nord.title, lindenstrasse.title)) { titles(GroupSearchRequest()) }
        assertEquals(listOf(lindenstrasse.title), titles(GroupSearchRequest("linden")))
        assertEquals(2, titles(GroupSearchRequest("weststadt")).size)
        assertEquals(2, titles(GroupSearchRequest(daysOfWeek = setOf(DayOfWeek.TUESDAY))).size)
        assertEquals(listOf(lindenstrasse.title), titles(GroupSearchRequest(daysOfWeek = setOf(DayOfWeek.TUESDAY), dayTimes = setOf(DayTime.EVENING))))
        assertEquals(emptyList<String>(), titles(GroupSearchRequest(daysOfWeek = setOf(DayOfWeek.TUESDAY), dayTimes = setOf(DayTime.MORNING))))
        assertEquals(tuesdayEvening, search(GroupSearchRequest("linden")).single().next!!.start)

        guard.updateSchedule(leader, nord.id, second.id, ScheduleChangeRequest(tuesdayEvening, tuesdayEvening.plusHours(1), ScheduleFrequency.WEEKLY))
        eventually(2) { titles(GroupSearchRequest(dayTimes = setOf(DayTime.EVENING))).size }
        guard.removeSchedule(leader, nord.id, second.id)
        eventually(listOf(lindenstrasse.title)) { titles(GroupSearchRequest(daysOfWeek = setOf(DayOfWeek.TUESDAY))) }
    }

    @Test
    fun findsByProperties() {
        val focus = propertyService.create(actor, PropertyChangeRequest("focus", PropertyType.NUMBER, 1, 5), emptyMap()).id
        val open = propertyService.create(actor, PropertyChangeRequest("open", PropertyType.BOOLEAN), emptyMap()).id
        createGroup("A", properties = mapOf(focus to "5", open to "true"))
        createGroup("B", properties = mapOf(focus to "2", open to "false"))

        eventually(listOf("A", "B")) { titles(GroupSearchRequest()) }
        assertEquals(listOf("A"), titles(GroupSearchRequest(properties = listOf(GroupPropertyFilter(open, "true")))))
        assertEquals(listOf("B"), titles(GroupSearchRequest(properties = listOf(GroupPropertyFilter(focus, max = 3)))))
        assertEquals(emptyList<String>(), titles(GroupSearchRequest(properties = listOf(GroupPropertyFilter(focus, min = 3), GroupPropertyFilter(open, "false")))))
    }

    @Test
    fun draftsAreOnlyVisibleForModerators() {
        createGroup("draft", GroupStatus.DRAFT)
        val request = GroupSearchRequest(status = setOf(GroupStatus.DRAFT))

        eventually(listOf("draft")) { titles(request, leader) }
        assertEquals(emptyList<String>(), titles(request))
        assertEquals(emptyList<String>(), titles(GroupSearchRequest(), leader))
        assertEquals(listOf("draft"), titles(GroupSearchRequest(ownGroups = true), leader))
    }

    @Test
    fun membershipAndDeletionAreIndexed() {
        val group = createGroup("group")
        val member = guard.join(user, group.id, MemberJoinRequest("secret", false, false))!!
        eventually(true) { search(GroupSearchRequest(ownGroups = true)).singleOrNull()?.requested }
        val own = search(GroupSearchRequest()).single()
        assertFalse(own.canEdit)
        assertEquals(0, own.requestAmount)
        assertTrue(own.leaders.single().email.isEmpty())
        assertEquals(1, search(GroupSearchRequest(), leader).single().requestAmount)

        val requested = MemberSearchRequest(status = setOf(MemberStatus.REQUESTED))
        assertThrows<InsufficientPermissionsException> { memberGuard.search(user, requested, Pageable.from(0, 20)) }
        eventually(listOf("group")) { memberGuard.search(admin, requested, Pageable.from(0, 20)).result.content.map { it.groupTitle } }
        eventually(1) { memberGuard.search(admin, MemberSearchRequest("user-id", setOf(group.id)), Pageable.from(0, 20)).result.content.size }

        guard.confirmMember(leader, group.id, member.id)
        eventually(2) { search(GroupSearchRequest()).single().memberAmount }
        eventually(0) { memberGuard.search(admin, requested, Pageable.from(0, 20)).result.content.size }

        guard.delete(leader, group.id)
        eventually(0) { titles(GroupSearchRequest()).size }
        eventually(0) { memberGuard.search(admin, MemberSearchRequest(), Pageable.from(0, 20)).result.content.size }
    }

    @Test
    fun availabilityFollowsTheMembers() {
        val open = createGroup("open")
        val request = GroupChangeRequest(GroupType.HOME, "small", "short", "long", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap(), true, 2)
        val small = guard.create(leader, request)
        eventually(listOf("open", "small")) { titles(GroupSearchRequest(openOnly = true)) }
        assertEquals(listOf(null, 1), search(GroupSearchRequest()).map { it.freeSeats })

        val member = guard.join(user, small.id, MemberJoinRequest("", false, false))!!
        guard.confirmMember(leader, small.id, member.id)
        eventually(listOf("open")) { titles(GroupSearchRequest(openOnly = true)) }
        assertEquals(GroupAvailability.FULL, search(GroupSearchRequest("small")).single().availability)

        guard.update(leader, small.id, request.copy(maxMembers = 3))
        guard.update(leader, open.id, request.copy(title = "open", openForRequests = false))
        eventually(listOf("small")) { titles(GroupSearchRequest(openOnly = true)) }
    }

    @Test
    fun areaChangesAreIndexed() {
        createGroup("group")
        areaService.update(actor, area.id, AreaChangeRequest("Nordstadt", 48.8, 9.18, 1000))
        eventually(listOf("Nordstadt")) { search(GroupSearchRequest("nordstadt")).map { it.areaName } }
    }
}
