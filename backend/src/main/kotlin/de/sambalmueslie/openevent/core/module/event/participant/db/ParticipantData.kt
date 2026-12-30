package de.sambalmueslie.openevent.core.module.event.participant.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantChangeRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantDetails
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantStatus
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountDetails
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

@Entity(name = "Participant")
@Table(name = "participant")
data class ParticipantData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,

    @Column var registrationId: Long,
    @Column var accountId: Long,

    @Column var size: Long,
    @Column var note: String,

    @Column @Enumerated(EnumType.STRING) var status: ParticipantStatus,
    @Column var rank: Int,
    @Column var waitingList: Boolean,
    @Column var privacyConfirmed: LocalDateTime? = null,
    @Column var cancelToken: String,
    @Column @Enumerated(EnumType.STRING) var trust: ParticipantTrust,
    @Column var reviewToken: String,

    @Column var created: LocalDateTime = LocalDateTime.now(),
    @Column var updated: LocalDateTime? = null
) : DataObject {
    companion object {
        fun create(
            registration: Registration,
            account: Account,
            request: ParticipantChangeRequest,
            timestamp: LocalDateTime
        ): ParticipantData {
            return ParticipantData(
                0,
                registration.id,
                account.id,
                request.size,
                request.note,
                request.status,
                request.rank,
                request.waitingList,
                request.privacyConfirmed,
                UUID.randomUUID().toString(),
                request.trust,
                UUID.randomUUID().toString(),
                timestamp
            )
        }
    }

    fun convert(account: AccountInfo): Participant {
        return Participant(id, size, note, status, rank, waitingList, account, updated ?: created, trust)
    }

    fun convert(account: AccountDetails): ParticipantDetails {
        return ParticipantDetails(id, size, note, status, rank, waitingList, account, updated ?: created, trust)
    }

    fun update(request: ParticipantChangeRequest, timestamp: LocalDateTime): ParticipantData {
        size = request.size
        note = request.note
        status = request.status
        rank = request.rank
        waitingList = request.waitingList
        updated = timestamp
        return this
    }

    fun changeTrust(value: ParticipantTrust, timestamp: LocalDateTime): ParticipantData {
        trust = value
        updated = timestamp
        return this
    }
}
