package de.sambalmueslie.openevent.core.module.event.participant.api

import de.sambalmueslie.openevent.common.BusinessObject
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import java.time.LocalDateTime

data class Participant(
    override val id: Long,
    val size: Long,
    val note: String,
    val status: ParticipantStatus,
    val rank: Int,
    val waitingList: Boolean,
    val author: AccountInfo,
    val timestamp: LocalDateTime,
    val trust: ParticipantTrust = ParticipantTrust.ACCEPTED,
) : BusinessObject<Long>
