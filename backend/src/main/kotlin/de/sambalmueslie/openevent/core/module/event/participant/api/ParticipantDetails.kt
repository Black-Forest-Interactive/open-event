package de.sambalmueslie.openevent.core.module.event.participant.api

import de.sambalmueslie.openevent.common.BusinessObject
import de.sambalmueslie.openevent.core.platform.account.api.AccountDetails
import java.time.LocalDateTime

data class ParticipantDetails(
    override val id: Long,
    val size: Long,
    val note: String,
    val status: ParticipantStatus,
    val rank: Int,
    val waitingList: Boolean,
    val author: AccountDetails,
    val timestamp: LocalDateTime,
    val trust: ParticipantTrust = ParticipantTrust.ACCEPTED,
) : BusinessObject<Long>
