package de.sambalmueslie.openevent.core.module.event.participant.db


import de.sambalmueslie.openevent.common.DataObjectRepository
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface ParticipantRepository : DataObjectRepository<Long, ParticipantData> {

    fun findByRegistrationId(id: Long): List<ParticipantData>
    fun findByRegistrationIdAndAccountId(registrationId: Long, accountId: Long): ParticipantData?
    fun findByCancelToken(cancelToken: String): ParticipantData?
    fun findByReviewToken(reviewToken: String): ParticipantData?
    fun findByAccountIdAndTrust(accountId: Long, trust: ParticipantTrust): List<ParticipantData>
    fun findByRegistrationIdIn(regIds: Set<Long>): List<ParticipantData>
}
