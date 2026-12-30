package de.sambalmueslie.openevent.core.module.event.participant.api


import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import java.time.LocalDateTime

class ParticipantChangeRequest(
    val size: Long,
    val note: String,
    val status: ParticipantStatus,
    val rank: Int,
    val waitingList: Boolean,
    val privacyConfirmed: LocalDateTime? = null,
    val trust: ParticipantTrust = ParticipantTrust.OPEN,
) : BusinessObjectChangeRequest
