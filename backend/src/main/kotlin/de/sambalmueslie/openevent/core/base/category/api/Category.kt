package de.sambalmueslie.openevent.core.base.category.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Category(
    override val id: Long,
    val name: String,
    val iconUrl: String
) : BusinessObject<Long>
