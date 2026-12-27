package de.sambalmueslie.openevent.core.logic.group

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.audience.AudienceCrudService
import de.sambalmueslie.openevent.core.base.category.CategoryCrudService
import de.sambalmueslie.openevent.core.base.channel.ChannelCrudService
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelType
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.base.property.PropertyCrudService
import de.sambalmueslie.openevent.core.base.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.base.property.api.PropertyType
import de.sambalmueslie.openevent.core.base.schedule.ScheduleCrudService
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupProperty
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberData
import de.sambalmueslie.openevent.core.module.group.member.db.MemberRepository
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.AddressTestData
import de.sambalmueslie.openevent.testdata.AudienceTestData
import de.sambalmueslie.openevent.testdata.CategoryTestData
import io.micronaut.data.exceptions.DataAccessException
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@MicronautTest
class GroupIntegrationTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var addressService: AddressCrudService

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var audienceService: AudienceCrudService

    @Inject
    lateinit var categoryService: CategoryCrudService

    @Inject
    lateinit var channelService: ChannelCrudService

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var memberService: MemberCrudService

    @Inject
    lateinit var memberRepository: MemberRepository

    @Inject
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var propertyService: PropertyCrudService

    @Inject
    lateinit var scheduleService: ScheduleCrudService

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private fun createArea(actor: Account) = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())

    private fun groupRequest(area: Area, categoryIds: Set<Long> = emptySet(), audienceIds: Set<Long> = emptySet(), properties: Map<Long, String> = emptyMap()) =
        GroupChangeRequest(GroupType.HOME, "title", "short", "long", GroupStatus.ACTIVE, area.id, categoryIds, audienceIds, properties)

    private fun createGroup(actor: Account): Group = groupService.create(actor, groupRequest(createArea(actor)), emptyMap())

    @Test
    fun categoriesAndAudiences() {
        val actor = AccountTestData.createActor(accountStorage)
        val area = createArea(actor)
        val category = CategoryTestData.create(categoryService, actor)
        val audience = AudienceTestData.create(audienceService, actor)

        val group = groupService.create(actor, groupRequest(area, setOf(category.id), setOf(audience.id)), emptyMap())
        assertEquals(group, groupService.get(group.id))
        assertEquals(listOf(category), groupService.getCategories(group))
        assertEquals(listOf(audience), groupService.getAudiences(group))

        groupService.update(actor, group.id, groupRequest(area))
        assertTrue(groupService.getCategories(group).isEmpty())
        assertTrue(groupService.getAudiences(group).isEmpty())
    }

    @Test
    fun creatorIsActiveLeader() {
        val actor = AccountTestData.createActor(accountStorage)
        val group = createGroup(actor)

        val member = groupService.getMembers(group).single()
        assertEquals(actor.id, member.accountId)
        assertEquals(MemberRole.LEADER, member.role)
        assertEquals(MemberStatus.ACTIVE, member.status)

        val created = groupService.update(actor, -1, groupRequest(createArea(actor)))
        assertEquals(MemberRole.LEADER, groupService.getMembers(created).single().role)
    }

    @Test
    fun properties() {
        val actor = AccountTestData.createActor(accountStorage)
        val area = createArea(actor)
        val focus = propertyService.create(actor, PropertyChangeRequest("focus", PropertyType.NUMBER, 1, 5, "1 = few, 5 = many"), emptyMap())
        assertEquals("1 = few, 5 = many", propertyService.get(focus.id)!!.description)
        val childcare = propertyService.create(actor, PropertyChangeRequest("childcare", PropertyType.BOOLEAN), emptyMap())

        val request = groupRequest(area, properties = mapOf(childcare.id to "true", focus.id to "3"))
        val group = groupService.create(actor, request, emptyMap())
        assertEquals(listOf(GroupProperty(focus, "3"), GroupProperty(childcare, "true")), groupService.getProperties(group))

        assertThrows(InvalidRequestException::class.java) {
            groupService.update(actor, group.id, groupRequest(area, properties = mapOf(focus.id to "6")))
        }
        assertThrows(InvalidRequestException::class.java) {
            groupService.updateProperty(actor, focus.id, PropertyChangeRequest("focus", PropertyType.TEXT))
        }

        groupService.update(actor, group.id, groupRequest(area, properties = mapOf(focus.id to "4")))
        assertEquals(listOf(GroupProperty(focus, "4")), groupService.getProperties(group))

        groupService.deleteProperty(actor, focus.id)
        assertTrue(groupService.getProperties(group).isEmpty())

        groupService.update(actor, group.id, groupRequest(area, properties = mapOf(childcare.id to "false")))
        assertEquals(group, groupService.delete(actor, group.id))
    }

    @Test
    fun schedules() {
        val actor = AccountTestData.createActor(accountStorage)
        val group = createGroup(actor)
        val request = ScheduleChangeRequest(timestamp, timestamp.plusHours(2), ScheduleFrequency.WEEKLY)
        val first = scheduleService.create(actor, request, emptyMap())
        val second = scheduleService.create(actor, request, emptyMap())

        listOf(first, second, second).forEach { groupService.assign(group, it) }
        assertEquals(setOf(first, second), groupService.getSchedules(group).toSet())

        groupService.revoke(group, first)
        assertEquals(listOf(second), groupService.getSchedules(group))

        scheduleService.delete(actor, second.id)
        assertTrue(groupService.getSchedules(group).isEmpty())
    }

    @Test
    fun channelsAreOnlyVisibleForActiveMembers() {
        val leader = AccountTestData.createActor(accountStorage)
        val user = accountStorage.create(AccountTestData.accountRequest())
        val group = createGroup(leader)

        val chat = channelService.create(leader, ChannelChangeRequest(ChannelType.SIGNAL, "chat", "https://signal.group/#abc"))
        val mail = channelService.create(leader, ChannelChangeRequest(ChannelType.MAIL, "mail", "mailto:group@example.com"))
        listOf(mail, chat, chat).forEach { groupService.assign(group, it) }
        assertEquals(listOf(chat, mail), groupService.getChannels(leader, group))

        assertThrows(IllegalAccessException::class.java) { groupService.getChannels(user, group) }
        memberService.request(user, group, MemberJoinRequest("", false, false))
        assertThrows(IllegalAccessException::class.java) { groupService.getChannels(user, group) }

        val updated = channelService.update(user, chat.id, ChannelChangeRequest(ChannelType.SIGNAL, "new", chat.url))
        assertEquals(chat.copy(name = "new"), updated)
        assertEquals(leader.id, updated.ownerId)

        channelService.delete(leader, chat.id)
        assertEquals(listOf(mail), groupService.getChannels(leader, group))
        assertEquals(group, groupService.delete(leader, group.id))
    }

    @Test
    fun memberRequestIsConfirmedAfterAddressWasDeleted() {
        val leader = AccountTestData.createActor(accountStorage)
        val user = accountStorage.create(AccountTestData.accountRequest())
        val address = AddressTestData.create(addressService, user, user)
        val group = createGroup(leader)

        val requested = memberService.request(user, group, MemberJoinRequest("note", true, false, address.id))
        assertEquals(address.id, requested.addressId)

        addressService.delete(user, address.id)
        val confirmed = memberService.confirm(leader, group, requested.id)
        assertEquals(requested.copy(status = MemberStatus.ACTIVE, addressId = null), confirmed)
    }

    @Test
    fun deleteGroup() {
        val actor = AccountTestData.createActor(accountStorage)
        val category = CategoryTestData.create(categoryService, actor)
        val area = createArea(actor)
        val group = groupService.create(actor, groupRequest(area, setOf(category.id)), emptyMap())
        memberService.request(actor, group, MemberJoinRequest("", false, false))
        assertThrows(InvalidRequestException::class.java) { groupService.deleteArea(actor, area.id) }

        assertEquals(group, groupService.delete(actor, group.id))

        assertNull(groupService.get(group.id))
        assertTrue(groupService.getMembers(group).isEmpty())
        assertEquals(area, groupService.deleteArea(actor, area.id))
    }

    @Test
    fun databaseRejectsDuplicateMember() {
        val actor = AccountTestData.createActor(accountStorage)
        val group = createGroup(actor)
        val request = MemberChangeRequest(MemberRole.MEMBER, MemberStatus.REQUESTED, "", false, false, null)

        assertThrows(DataAccessException::class.java) {
            memberRepository.save(MemberData.create(actor, group, request, timestamp))
        }
    }

    private val permissionSetRequest = PermissionSetChangeRequest("Leitung", "", setOf("group.read"))

    @Test
    fun permissionSetsFollowTheMembership() {
        val actor = AccountTestData.createActor(accountStorage)
        val visitor = accountStorage.create(AccountTestData.accountRequest(externalId = "visitor"))
        val group = createGroup(actor)
        val permissionSet = permissionSetService.create(actor, permissionSetRequest, emptyMap())
        val accounts = { permissionSetService.getAccounts(permissionSet) }

        repeat(2) { groupService.assign(group, permissionSet) }
        assertEquals(listOf(permissionSet), groupService.getPermissionSets(group))
        assertEquals(listOf(actor), accounts())

        val member = memberService.request(visitor, group, MemberJoinRequest("", false, false, null))
        assertEquals(listOf(actor), accounts())
        memberService.confirm(actor, group, member.id)
        assertEquals(listOf(actor, visitor), accounts())

        groupService.update(actor, group.id, groupRequest(createArea(actor)).copy(status = GroupStatus.ENDED))
        assertTrue(accounts().isEmpty())
        groupService.update(actor, group.id, groupRequest(createArea(actor)))
        assertEquals(listOf(actor, visitor), accounts())

        memberService.update(actor, member.id, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.INACTIVE, "", false, false, null))
        assertEquals(listOf(actor), accounts())

        groupService.revoke(group, permissionSet)
        assertTrue(accounts().isEmpty())

        groupService.assign(group, permissionSet)
        assertEquals(listOf(actor), accounts())
        groupService.delete(actor, group.id)
        assertTrue(accounts().isEmpty())
        assertEquals(permissionSet, permissionSetService.get(permissionSet.id))
    }

    @Test
    fun leavingAlsoRevokesThePersonalAssignment() {
        val actor = AccountTestData.createActor(accountStorage)
        val visitor = accountStorage.create(AccountTestData.accountRequest(externalId = "visitor"))
        val group = createGroup(actor)
        val viaGroup = permissionSetService.create(actor, permissionSetRequest, emptyMap())
        val personal = permissionSetService.create(actor, permissionSetRequest, emptyMap())
        listOf(viaGroup, personal).forEach { permissionSetService.assign(it, visitor) }
        groupService.assign(group, viaGroup)

        val member = memberService.create(actor, group, visitor, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
        assertEquals(listOf(viaGroup, personal), permissionSetService.getByAccount(visitor))

        memberService.delete(actor, member.id)
        assertEquals(listOf(personal), permissionSetService.getByAccount(visitor))
    }

    @Test
    fun permissionSetRemainsWhileAnotherGroupProvidesIt() {
        val actor = AccountTestData.createActor(accountStorage)
        val first = createGroup(actor)
        val second = createGroup(actor)
        val permissionSet = permissionSetService.create(actor, permissionSetRequest, emptyMap())
        listOf(first, second).forEach { groupService.assign(it, permissionSet) }

        groupService.delete(actor, first.id)
        assertEquals(listOf(permissionSet), permissionSetService.getByAccount(actor))
        groupService.delete(actor, second.id)
        assertTrue(permissionSetService.getByAccount(actor).isEmpty())
    }
}
