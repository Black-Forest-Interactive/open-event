package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.category.db.CategoryStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import jakarta.inject.Singleton

@Singleton
class GroupCategoryRelationService(
    private val repository: GroupCategoryRelationRepository,
    private val storage: CategoryStorage,
) {

    fun get(group: Group): List<Category> {
        val categoryIds = repository.findByGroupId(group.id).map { it.categoryId }.toSet()
        return storage.getByIds(categoryIds)
    }

    fun set(group: Group, categories: List<Category>) {
        val existingIds = repository.findByGroupId(group.id).map { it.categoryId }.toSet()
        val newIds = categories.map { it.id }.toSet()

        val toAdd = (newIds - existingIds).map { GroupCategoryRelation(group.id, it) }
        if (toAdd.isNotEmpty()) repository.saveAll(toAdd)

        (existingIds - newIds).forEach { repository.deleteByCategoryIdAndGroupId(it, group.id) }
    }

    fun delete(data: GroupData) {
        repository.deleteByGroupId(data.id)
    }
}
