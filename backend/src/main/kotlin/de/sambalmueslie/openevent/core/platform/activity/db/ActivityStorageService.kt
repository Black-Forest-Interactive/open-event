package de.sambalmueslie.openevent.core.platform.activity.db

import com.github.benmanes.caffeine.cache.Caffeine
import com.github.benmanes.caffeine.cache.LoadingCache
import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.ActivityStorage
import de.sambalmueslie.openevent.core.platform.activity.api.*
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

@Singleton
class ActivityStorageService(
    private val repository: ActivityRepository,
    private val converter: ActivityConverter,

    private val subscriberRelationService: ActivitySubscriberRelationService,
    private val moduleService: ModuleService,

    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Activity, ActivityChangeRequest, ActivityData>(
    repository,
    converter,
    cacheService,
    Activity::class,
    logger
), ActivityStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ActivityStorageService::class.java)
        private const val ACTOR_REFERENCE = "actor"
        private const val SOURCE_REFERENCE = "source"
        private const val TYPE_REFERENCE = "type"
    }

    override fun create(request: ActivityChangeRequest, actor: Account, source: ActivitySource, type: ActivityType): Activity {
        return create(request, mapOf(Pair(ACTOR_REFERENCE, actor), Pair(SOURCE_REFERENCE, source), Pair(TYPE_REFERENCE, type)))
    }

    override fun createData(request: ActivityChangeRequest, properties: Map<String, Any>): ActivityData {
        val actor = properties[ACTOR_REFERENCE] as? Account ?: throw InvalidRequestException("Cannot find account")
        val source = properties[SOURCE_REFERENCE] as? ActivitySource ?: throw InvalidRequestException("Cannot find source")
        val type = properties[TYPE_REFERENCE] as? ActivityType ?: throw InvalidRequestException("Cannot find type")
        unreadInfosCache.invalidateAll()
        return ActivityData.create(actor, request, source, type, timeProvider.now())
    }

    override fun updateData(data: ActivityData, request: ActivityChangeRequest): ActivityData {
        unreadInfosCache.invalidateAll()
        return data.update(request, timeProvider.now())
    }

    override fun deleteDependencies(data: ActivityData) {
        subscriberRelationService.deleteByActivityId(setOf(data.id))
        unreadInfosCache.invalidateAll()
    }

    override fun getRecentForAccount(account: Account, pageable: Pageable): Page<Activity> {
        val activities = repository.findRecentForAccount(account.id, emptySet(), pageable)
        return converter.convert(activities)
    }

    override fun getRecentInfosForAccount(account: Account, pageable: Pageable): Page<ActivityInfo> {
        val activities = converter.convert(repository.findRecentForAccount(account.id, moduleService.getDisabledActivitySources(), pageable))
        val subscriptions =
            subscriberRelationService.getByActivityIds(activities.map { it.id }.toSet()).associateBy { it.activityId }
        return activities.map { ActivityInfo(it, subscriptions[it.id]?.read ?: true) }
    }

    override fun markRead(account: Account, id: Long): Activity? {
        val relation = subscriberRelationService.markRead(account, id) ?: return null
        unreadInfosCache.invalidate(relation.accountId)
        return get(id)
    }

    override fun markReadSingle(account: Account, id: Long) {
        subscriberRelationService.markReadSingle(account, id)
        unreadInfosCache.invalidate(account.id)
    }

    override fun markReadAll(account: Account) {
        subscriberRelationService.markReadAll(account)
        unreadInfosCache.invalidate(account.id)
    }

    override fun getUnreadInfosForAccount(account: Account): List<ActivityInfo> {
        val cached = unreadInfosCache[account.id]
        if (cached.disabledSources == moduleService.getDisabledActivitySources()) return cached.infos
        unreadInfosCache.invalidate(account.id)
        return unreadInfosCache[account.id].infos
    }

    private data class UnreadInfos(val disabledSources: Set<String>, val infos: List<ActivityInfo>)

    private val unreadInfosCache: LoadingCache<Long, UnreadInfos> =
        cacheService.register(ActivityInfo::class.java.simpleName) {
            Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfterWrite(1, TimeUnit.HOURS)
                .recordStats()
                .build { accountId -> collectUnreadInfosForAccount(accountId) }
        }

    private fun collectUnreadInfosForAccount(accountId: Long): UnreadInfos {
        val disabledSources = moduleService.getDisabledActivitySources()
        val page = subscriberRelationService.getUnreadForAccount(accountId, disabledSources)
        val recentSubscriptions = page.associateBy { it.activityId }
        val activities = converter.convert(repository.findByIdIn(recentSubscriptions.keys))
        val infos = activities.sortedByDescending { it.timestamp }.map { ActivityInfo(it, recentSubscriptions[it.id]?.read ?: true) }
        return UnreadInfos(disabledSources, infos)
    }

    override fun getUnreadForAccount(account: Account, timestamp: LocalDateTime, pageable: Pageable): Page<Activity> {
        val content = subscriberRelationService.getUnreadForAccount(account.id, moduleService.getDisabledActivitySources(), timestamp, pageable)
        val activityIds = content.map { it.activityId }.toSet()
        val activities = converter.convert(repository.findByIdIn(activityIds))
        return Page.of(activities, content.pageable, content.totalSize)
    }

    override fun countUnreadForAccount(account: Account): Long {
        return subscriberRelationService.countUnreadForAccount(account.id, moduleService.getDisabledActivitySources())
    }


    override fun findBefore(timestamp: LocalDateTime, pageable: Pageable): Page<Activity> {
        return converter.convert(repository.findByCreatedLessThan(timestamp, pageable))
    }

    override fun deleteAll(activities: List<Activity>) {
        val activityIds = activities.map { it.id }.toSet()
        subscriberRelationService.deleteByActivityId(activityIds)
        unreadInfosCache.invalidateAll()
        invalidateAll()
    }

}