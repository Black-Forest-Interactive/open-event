package de.sambalmueslie.openevent.core.platform.activity.api

import de.sambalmueslie.openevent.common.BusinessObject

data class ActivitySource(
    override val id: Long,
    val key: String,
) : BusinessObject<Long> {
    companion object {
        fun default(): ActivitySource {
            return ActivitySource(0, "default")
        }
    }
}
