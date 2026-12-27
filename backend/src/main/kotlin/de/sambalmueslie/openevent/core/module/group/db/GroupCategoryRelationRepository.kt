package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupCategoryRelationRepository : GenericRepository<GroupCategoryRelation, Long> {
    fun findByGroupId(groupId: Long): List<GroupCategoryRelation>

    fun saveAll(relations: List<GroupCategoryRelation>): List<GroupCategoryRelation>
    fun deleteByCategoryIdAndGroupId(categoryId: Long, groupId: Long)
    fun deleteByGroupId(groupId: Long)
}
