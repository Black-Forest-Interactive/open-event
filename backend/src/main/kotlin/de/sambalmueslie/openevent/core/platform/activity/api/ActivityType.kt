package de.sambalmueslie.openevent.core.platform.activity.api

import de.sambalmueslie.openevent.common.BusinessObject

data class ActivityType(
    override val id: Long,
    val key: String,
): BusinessObject<Long>
