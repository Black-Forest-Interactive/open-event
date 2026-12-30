package de.sambalmueslie.openevent.core.platform.account.db

import de.sambalmueslie.openevent.common.SimpleDataObject
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisableRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledReason
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Account")
@Table(name = "account")
data class AccountData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,
    @Column var externalId: String?,
    @Column var name: String,
    @Column var iconUrl: String,
    @Column var lastLoginDate: LocalDateTime?,

    @Column var serviceAccount: Boolean,
    @Column var idpLinked: Boolean,
    @Column @Enumerated(EnumType.STRING) var status: AccountStatus,
    @Column var confirmed: LocalDateTime?,
    @Column var confirmedBy: Long?,
    @Column var disabled: LocalDateTime?,
    @Column var disabledBy: Long?,
    @Column @Enumerated(EnumType.STRING) var disabledReason: AccountDisabledReason?,
    @Column var disabledNote: String?,

    @Column var lastSync: LocalDateTime,
    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : SimpleDataObject<Account> {

    companion object {
        fun create(
            request: AccountChangeRequest,
            serviceAccount: Boolean,
            idpLinked: Boolean,
            timestamp: LocalDateTime
        ): AccountData {
            return AccountData(
                0,
                request.externalId,
                request.name,
                request.iconUrl,
                timestamp,
                serviceAccount,
                idpLinked,
                AccountStatus.NEW,
                null,
                null,
                null,
                null,
                null,
                null,
                timestamp,
                timestamp,
            )
        }
    }

    override fun convert(): Account {
        return Account(id, externalId, name, iconUrl, created, lastLoginDate, serviceAccount, idpLinked, status, confirmed, confirmedBy)
    }

    fun update(request: AccountChangeRequest, timestamp: LocalDateTime): AccountData {
        name = request.name
        iconUrl = request.iconUrl
        updated = timestamp
        return this
    }

    fun login(timestamp: LocalDateTime): AccountData {
        lastLoginDate = timestamp
        if (status == AccountStatus.INACTIVE) status = getActiveStatus()
        return this
    }

    fun confirm(actorId: Long, timestamp: LocalDateTime): AccountData {
        if (confirmed != null) return this
        confirmed = timestamp
        confirmedBy = actorId
        updated = timestamp
        if (status == AccountStatus.NEW) status = AccountStatus.CONFIRMED
        return this
    }

    fun disable(actorId: Long, request: AccountDisableRequest, timestamp: LocalDateTime): AccountData {
        if (status != AccountStatus.DISABLED) {
            disabled = timestamp
            disabledBy = actorId
        }
        status = AccountStatus.DISABLED
        disabledReason = request.reason
        disabledNote = request.note.trim()
        updated = timestamp
        return this
    }

    fun enable(timestamp: LocalDateTime): AccountData {
        if (status != AccountStatus.DISABLED) return this
        status = getActiveStatus()
        disabled = null
        disabledBy = null
        disabledReason = null
        disabledNote = null
        lastLoginDate = timestamp
        updated = timestamp
        return this
    }

    fun toDisabledInfo(): AccountDisabledInfo? {
        val timestamp = disabled ?: return null
        return AccountDisabledInfo(timestamp, disabledBy, disabledReason ?: AccountDisabledReason.OTHER, disabledNote.orEmpty())
    }

    fun markInactive(timestamp: LocalDateTime): AccountData {
        if (status == AccountStatus.DISABLED) return this
        status = AccountStatus.INACTIVE
        updated = timestamp
        return this
    }

    private fun getActiveStatus() = if (confirmed == null) AccountStatus.NEW else AccountStatus.CONFIRMED

    fun setExternalId(externalId: String, timestamp: LocalDateTime): AccountData {
        this.externalId = externalId
        this.idpLinked = true
        this.updated = timestamp
        return this
    }
}
