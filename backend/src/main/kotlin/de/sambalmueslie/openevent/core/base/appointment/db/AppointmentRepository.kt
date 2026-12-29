package de.sambalmueslie.openevent.core.base.appointment.db

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import java.time.LocalDate
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface AppointmentRepository : DataObjectRepository<Long, AppointmentData> {
    fun findByIdInAndFinishGreaterThanOrderByStart(ids: Set<Long>, finish: LocalDateTime): List<AppointmentData>
    fun findByStatusAndStartBetween(status: AppointmentStatus, from: LocalDateTime, to: LocalDateTime): List<AppointmentData>
    fun findByStatusAndAskAgainAndRespondUntilBetween(status: AppointmentStatus, askAgain: Boolean, from: LocalDate, to: LocalDate): List<AppointmentData>
}
