package de.sambalmueslie.openevent.core.module.group.booking.approval.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface RoomBookingApprovalRepository : DataObjectRepository<Long, RoomBookingApprovalData> {
    fun findByToken(token: String): RoomBookingApprovalData?
}
