package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.audience.AudienceCrudService
import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.CategoryCrudService
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.property.PropertyCrudService
import de.sambalmueslie.openevent.core.base.property.api.Property
import de.sambalmueslie.openevent.core.base.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.base.property.api.PropertyType
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.db.GroupStorage
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class GroupCrudServiceTest {

    private val areaService = mockk<AreaCrudService>()
    private val storage = mockk<GroupStorage>()
    private val memberService = mockk<MemberCrudService>()
    private val categoryService = mockk<CategoryCrudService>()
    private val audienceService = mockk<AudienceCrudService>()
    private val propertyService = mockk<PropertyCrudService>(relaxed = true)
    private val permissionService = mockk<GroupPermissionService> {
        every { syncAfter(any(), any<() -> Any?>()) } answers { secondArg<() -> Any?>().invoke() }
    }
    private val service = GroupCrudService(storage, areaService, memberService, categoryService, audienceService, propertyService, mockk(), mockk(), mockk(), permissionService)
    private val request = GroupChangeRequest(GroupType.HOME, "title", "", "", GroupStatus.DRAFT, 5, setOf(10), setOf(20), mapOf(30L to "3"))

    @Test
    fun createAndUpdateSetCategoriesAndAudiences() {
        val actor = mockk<Account>()
        val group = Group(1, GroupType.HOME, "title", "", "", GroupStatus.DRAFT, 5)
        val categories = listOf(mockk<Category>())
        val audiences = listOf(mockk<Audience>())
        every { areaService.get(5) } returns Area(5, "Weststadt", 49.0, 8.4, 1500)
        every { categoryService.getByIds(setOf(10)) } returns categories
        every { audienceService.getByIds(setOf(20)) } returns audiences
        every { storage.create(request, any()) } returns group
        every { storage.get(1) } returns group
        every { storage.update(1, request) } returns group
        val leader = MemberChangeRequest(MemberRole.LEADER, MemberStatus.ACTIVE, "", false, false, null)
        every { memberService.create(actor, group, actor, leader) } returns mockk()
        every { storage.setCategories(group, categories) } just Runs
        every { storage.setAudiences(group, audiences) } just Runs
        every { storage.setProperties(group, mapOf(30L to "3")) } just Runs

        assertEquals(group, service.create(actor, request, emptyMap()))
        assertEquals(group, service.update(actor, 1, request))

        verify(exactly = 1) { memberService.create(actor, group, actor, leader) }
        verify(exactly = 2) { storage.setCategories(group, categories) }
        verify(exactly = 2) { storage.setAudiences(group, audiences) }
        verify(exactly = 2) { storage.setProperties(group, mapOf(30L to "3")) }
        verify(exactly = 2) { propertyService.validateValues(mapOf(30L to "3")) }
    }

    @Test
    fun deleteRemovesMembersFirst() {
        val actor = mockk<Account>()
        val group = Group(1, GroupType.HOME, "title", "", "", GroupStatus.ACTIVE, 5)
        every { storage.get(1) } returns group
        every { memberService.deleteByGroup(actor, group) } just Runs
        every { storage.delete(1) } returns group

        assertEquals(group, service.delete(actor, 1))
        verifyOrder {
            memberService.deleteByGroup(actor, group)
            storage.delete(1)
        }
    }

    @Test
    fun areaHasToExist() {
        every { areaService.get(5) } returns Area(5, "Weststadt", 49.0, 8.4, 1500)
        service.isValid(request)

        every { areaService.get(5) } returns null
        assertThrows(InvalidRequestException::class.java) { service.isValid(request) }
    }

    @Test
    fun usedAreaCannotBeDeleted() {
        val actor = mockk<Account>()
        val area = Area(5, "Weststadt", 49.0, 8.4, 1500)
        every { areaService.delete(actor, 5) } returns area

        every { storage.existsByArea(5) } returns true
        assertThrows(InvalidRequestException::class.java) { service.deleteArea(actor, 5) }
        verify(exactly = 0) { areaService.delete(any(), any()) }

        every { storage.existsByArea(5) } returns false
        assertEquals(area, service.deleteArea(actor, 5))
    }

    @Test
    fun typeOfUsedPropertyCannotBeChanged() {
        val actor = mockk<Account>()
        val number = Property(1, "focus", PropertyType.NUMBER, 1, 5, "")
        val changeType = PropertyChangeRequest("focus", PropertyType.TEXT)
        val rename = PropertyChangeRequest("new", PropertyType.NUMBER, 1, 5)
        val renamed = number.copy(name = "new")
        val changed = number.copy(type = PropertyType.TEXT)
        every { propertyService.get(1) } returns number
        every { propertyService.update(actor, 1, rename) } returns renamed
        every { propertyService.update(actor, 1, changeType) } returns changed

        every { storage.existsByProperty(1) } returns true
        assertThrows(InvalidRequestException::class.java) { service.updateProperty(actor, 1, changeType) }
        assertEquals(renamed, service.updateProperty(actor, 1, rename))

        every { storage.existsByProperty(1) } returns false
        assertEquals(changed, service.updateProperty(actor, 1, changeType))
    }
}
