package de.sambalmueslie.openevent.core.platform.account.db


import de.sambalmueslie.openevent.common.DataObjectRepository
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.data.model.query.builder.sql.Dialect
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface AccountRepository : DataObjectRepository<Long, AccountData> {
    fun findByExternalId(externalId: String): AccountData?
    fun findByName(name: String, pageable: Pageable): Page<AccountData>

    fun findByStatusAndServiceAccountFalseOrderByCreatedDesc(status: AccountStatus, pageable: Pageable): Page<AccountData>
    fun findByStatusAndExternalIdIsNotNullAndServiceAccountFalseOrderByCreatedDesc(status: AccountStatus, pageable: Pageable): Page<AccountData>
    fun findByStatusInAndExternalIdIsNotNullAndServiceAccountFalseAndLastLoginDateBefore(status: Set<AccountStatus>, date: LocalDateTime): List<AccountData>

    @Query(
        value = "SELECT a.* FROM account a LEFT JOIN profile p ON p.id = a.id WHERE a.status = :status AND a.service_account = FALSE AND (a.status <> 'NEW' OR a.external_id IS NOT NULL) AND CONCAT_WS(' ', p.first_name, p.last_name, a.name, p.email) ILIKE :pattern ORDER BY a.created DESC, a.id DESC",
        countQuery = "SELECT COUNT(*) FROM account a LEFT JOIN profile p ON p.id = a.id WHERE a.status = :status AND a.service_account = FALSE AND (a.status <> 'NEW' OR a.external_id IS NOT NULL) AND CONCAT_WS(' ', p.first_name, p.last_name, a.name, p.email) ILIKE :pattern"
    )
    fun searchByStatus(status: String, pattern: String, pageable: Pageable): Page<AccountData>

    @Query("select a.* from account a inner join profile p on p.id = a.id WHERE p.email = :email LIMIT 1")
    fun findByEmail(email: String): AccountData?

}
