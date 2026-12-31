package de.sambalmueslie.openevent.core.module.notice.activity

import de.sambalmueslie.openevent.core.module.notice.NoticeEvent
import de.sambalmueslie.openevent.core.module.notice.NoticeEventListener
import de.sambalmueslie.openevent.core.module.notice.NoticeModule
import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.activity.ActivitySourceStorage
import de.sambalmueslie.openevent.core.platform.activity.ActivityTypeStorage
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.db.ActivitySubscriberRelationService
import de.sambalmueslie.openevent.core.platform.activity.handler.BaseActivityHandler
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton
class NoticeActivityHandler(
    service: ActivityCrudService,
    typeStorage: ActivityTypeStorage,
    sourceStorage: ActivitySourceStorage,
    subscriberService: ActivitySubscriberRelationService,
) : BaseActivityHandler(service, typeStorage, sourceStorage, subscriberService, logger), NoticeEventListener {

    companion object {
        private val logger = LoggerFactory.getLogger(NoticeActivityHandler::class.java)
    }

    override fun getSourceKey(): String = NoticeModule.KEY

    override fun getTypes(): Set<String> = NoticeEvent.entries.map { it.key }.toSet()

    override fun registerListener() = Unit

    override fun handle(actor: Account, notice: Notice, event: NoticeEvent, recipientIds: Set<Long>, reason: String) {
        val activity = create(actor, ActivityChangeRequest(notice.title, notice.id), event.key) ?: return
        notify(actor, activity, recipientIds)
    }

}
