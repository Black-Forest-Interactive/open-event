package de.sambalmueslie.openevent.core.platform.activity

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.platform.activity.api.ActivitySource
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityType
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityTypeChangeRequest

interface ActivityTypeStorage : Storage<Long, ActivityType, ActivityTypeChangeRequest> {
    fun create(request: ActivityTypeChangeRequest, source: ActivitySource): ActivityType
    fun findBySource(source: ActivitySource): List<ActivityType>
    fun findByKey(key: String): ActivityType?
    fun findByIds(ids: Set<Long>): List<ActivityType>
}