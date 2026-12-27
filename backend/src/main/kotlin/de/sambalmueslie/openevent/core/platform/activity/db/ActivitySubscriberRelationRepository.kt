package de.sambalmueslie.openevent.core.platform.activity.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface ActivitySubscriberRelationRepository :
    GenericRepository<ActivitySubscriberRelation, Long> {
    fun save(relation: ActivitySubscriberRelation): ActivitySubscriberRelation
    fun saveAll(relations: List<ActivitySubscriberRelation>): List<ActivitySubscriberRelation>

    fun findByAccountIdOrderByTimestamp(accountId: Long, pageable: Pageable): Page<ActivitySubscriberRelation>

    @Query("SELECT s.* FROM activity_subscriber s INNER JOIN activity a ON a.id = s.activity_id WHERE s.account_id = :accountId and s.read = false and a.source_id NOT IN (SELECT id FROM activity_source WHERE key IN (:disabledSources)) ORDER BY s.timestamp DESC LIMIT :limit")
    fun findUnreadForAccount(accountId: Long, disabledSources: Set<String>, limit: Int): List<ActivitySubscriberRelation>

    @Query(
        value = "SELECT s.* FROM activity_subscriber s INNER JOIN activity a ON a.id = s.activity_id WHERE s.account_id = :accountId and s.read = false and a.source_id NOT IN (SELECT id FROM activity_source WHERE key IN (:disabledSources)) and s.timestamp >= :timestamp ORDER BY s.timestamp",
        countQuery = "SELECT COUNT(*) FROM activity_subscriber s INNER JOIN activity a ON a.id = s.activity_id WHERE s.account_id = :accountId and s.read = false and a.source_id NOT IN (SELECT id FROM activity_source WHERE key IN (:disabledSources)) and s.timestamp >= :timestamp"
    )
    fun findUnreadForAccountSince(accountId: Long, disabledSources: Set<String>, timestamp: LocalDateTime, pageable: Pageable): Page<ActivitySubscriberRelation>

    @Query("SELECT COUNT(*) FROM activity_subscriber s INNER JOIN activity a ON a.id = s.activity_id WHERE s.account_id = :accountId and s.read = false and a.source_id NOT IN (SELECT id FROM activity_source WHERE key IN (:disabledSources))")
    fun countUnreadForAccount(accountId: Long, disabledSources: Set<String>): Long

    fun findByActivityIdAndAccountId(activityId: Long, accountId: Long): ActivitySubscriberRelation?
    fun updateByActivityIdAndAccountId(activityId: Long, accountId: Long, read: Boolean)
    fun updateByAccountId(accountId: Long, read: Boolean)
    fun findByActivityIdIn(activityIds: Set<Long>): List<ActivitySubscriberRelation>
    fun deleteByActivityIdIn(activityIds: Set<Long>)

}
