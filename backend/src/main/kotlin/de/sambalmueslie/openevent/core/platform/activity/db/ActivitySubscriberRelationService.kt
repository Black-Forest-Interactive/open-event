package de.sambalmueslie.openevent.core.platform.activity.db


import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.api.Activity
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.LocalDateTime

@Singleton
class ActivitySubscriberRelationService(
    private val repository: ActivitySubscriberRelationRepository
) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ActivitySubscriberRelationService::class.java)
        private const val MAX_UNREAD = 20
    }

    fun addSubscriber(activity: Activity, accountIds: Set<Long>) {
        val relations = accountIds.map { ActivitySubscriberRelation(activity.id, it, false, activity.timestamp) }
        repository.saveAll(relations)
    }

    fun getRecentForAccount(account: Account, pageable: Pageable): Page<ActivitySubscriberRelation> {
        return repository.findByAccountIdOrderByTimestamp(account.id, pageable)
    }

    fun getRecentForAccount(accountId: Long, pageable: Pageable): Page<ActivitySubscriberRelation> {
        return repository.findByAccountIdOrderByTimestamp(accountId, pageable)
    }

    fun markRead(account: Account, id: Long): ActivitySubscriberRelation? {
        val relation = repository.findByActivityIdAndAccountId(id, account.id) ?: return null
        relation.read = true
        repository.updateByActivityIdAndAccountId(id, account.id, true)
        return relation
    }

    fun markReadSingle(account: Account, id: Long) {
        repository.updateByActivityIdAndAccountId(id, account.id, true)
    }

    fun markReadAll(account: Account) {
        repository.updateByAccountId(account.id, true)
    }

    fun getUnreadForAccount(accountId: Long, disabledSources: Set<String>): List<ActivitySubscriberRelation> {
        return repository.findUnreadForAccount(accountId, disabledSources, MAX_UNREAD)
    }

    fun getUnreadForAccount(accountId: Long, disabledSources: Set<String>, timestamp: LocalDateTime, pageable: Pageable): Page<ActivitySubscriberRelation> {
        return repository.findUnreadForAccountSince(accountId, disabledSources, timestamp, pageable)
    }

    fun countUnreadForAccount(accountId: Long, disabledSources: Set<String>): Long {
        return repository.countUnreadForAccount(accountId, disabledSources)
    }

    fun getByActivityIds(activityIds: Set<Long>): List<ActivitySubscriberRelation> {
        return repository.findByActivityIdIn(activityIds)
    }

    fun deleteByActivityId(activityIds: Set<Long>) {
        repository.deleteByActivityIdIn(activityIds)
    }
}
