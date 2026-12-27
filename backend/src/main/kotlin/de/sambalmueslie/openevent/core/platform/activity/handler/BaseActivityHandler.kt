package de.sambalmueslie.openevent.core.platform.activity.handler

import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.activity.ActivitySourceStorage
import de.sambalmueslie.openevent.core.platform.activity.ActivityTypeStorage
import de.sambalmueslie.openevent.core.platform.activity.api.Activity
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.api.ActivitySource
import de.sambalmueslie.openevent.core.platform.activity.api.ActivitySourceChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityType
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.db.ActivitySubscriberRelationService
import org.slf4j.Logger

abstract class BaseActivityHandler(
    private val service: ActivityCrudService,

    private val typeStorage: ActivityTypeStorage,
    private val sourceStorage: ActivitySourceStorage,
    private val subscriberService: ActivitySubscriberRelationService,

    private val logger: Logger
) : ActivityHandler {

    private var source: ActivitySource = ActivitySource.default()
    private var types = mapOf<String, ActivityType>()

    final override fun setup() {
        val sourceKey = getSourceKey()
        source = sourceStorage.findByKey(sourceKey) ?: sourceStorage.create(ActivitySourceChangeRequest(sourceKey))
        val existing = typeStorage.findBySource(source).associateBy { it.key }
        types = getTypes().associateWith { existing[it] ?: typeStorage.create(ActivityTypeChangeRequest(it), source) }

        registerListener()
    }

    abstract fun getSourceKey(): String
    abstract fun getTypes(): Set<String>
    abstract fun registerListener()


    protected fun create(actor: Account, request: ActivityChangeRequest, type: String): Activity? {
        if (!service.isEnabled(source)) return null
        val t = types[type]
        if (t == null) {
            logger.warn("[${request.referenceId}] cannot find type '$type' - aborting activity creation")
            return null
        }
        return create(actor, request, source, t)
    }

    private fun create(actor: Account, request: ActivityChangeRequest, source: ActivitySource, type: ActivityType): Activity {
        logger.info("[${request.referenceId}] Create new activity ${request.title} for source ${source.key} and ${type.key} by ${actor.id}")
        return service.create(actor, request, source, type)
    }


    /** Delivers the activity to the recipients, except for the actor who already knows about it. */
    protected fun notify(actor: Account, activity: Activity, recipientIds: Set<Long>) {
        val subscriberIds = recipientIds - actor.id
        logger.info("[${activity.referenceId}] ${activity.type} notify ${subscriberIds.size} accounts")
        if (subscriberIds.isEmpty()) return
        subscriberService.addSubscriber(activity, subscriberIds)
    }
}
