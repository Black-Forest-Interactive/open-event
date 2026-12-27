package de.sambalmueslie.openevent.core.base.category.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.category.api.CategoryChangeRequest

interface CategoryStorage : Storage<Long, Category, CategoryChangeRequest> {
    fun findByName(name: String): Category?
}
