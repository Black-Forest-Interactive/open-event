package de.sambalmueslie.openevent.core.base.announcement.db


import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface AnnouncementRepository : DataObjectRepository<Long, AnnouncementData>
