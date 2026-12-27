package de.sambalmueslie.openevent.core.platform.activity

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.platform.activity.api.ActivitySource
import de.sambalmueslie.openevent.core.platform.activity.api.ActivitySourceChangeRequest

interface ActivitySourceStorage : Storage<Long, ActivitySource, ActivitySourceChangeRequest> {
    fun findByKey(key: String): ActivitySource?
    fun findByIds(ids: Set<Long>): List<ActivitySource>
}