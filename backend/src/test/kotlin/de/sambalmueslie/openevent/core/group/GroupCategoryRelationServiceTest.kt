package de.sambalmueslie.openevent.core.group

import de.sambalmueslie.openevent.core.category.api.Category
import de.sambalmueslie.openevent.core.category.db.CategoryStorage
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.group.api.GroupStatus
import de.sambalmueslie.openevent.core.group.api.GroupType
import de.sambalmueslie.openevent.core.group.db.GroupCategoryRelation
import de.sambalmueslie.openevent.core.group.db.GroupCategoryRelationRepository
import de.sambalmueslie.openevent.core.group.db.GroupCategoryRelationService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class GroupCategoryRelationServiceTest {

    private val repository = mockk<GroupCategoryRelationRepository>(relaxed = true)
    private val service = GroupCategoryRelationService(repository, mockk<CategoryStorage>())
    private val group = Group(1, GroupType.HOME, "title", "", "", GroupStatus.ACTIVE, 5)

    private fun category(value: Long) = mockk<Category> { every { id } returns value }

    @Test
    fun setAddsMissingAndRemovesObsolete() {
        every { repository.findByGroupId(1) } returns listOf(GroupCategoryRelation(1, 10), GroupCategoryRelation(1, 11))

        service.set(group, listOf(category(11), category(12)))

        verify(exactly = 1) { repository.saveAll(listOf(GroupCategoryRelation(1, 12))) }
        verify(exactly = 1) { repository.deleteByCategoryIdAndGroupId(10, 1) }
        verify(exactly = 0) { repository.deleteByCategoryIdAndGroupId(11, 1) }
    }
}
