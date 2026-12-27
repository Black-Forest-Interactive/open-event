package de.sambalmueslie.openevent.core.module.event.participant.api

import de.sambalmueslie.openevent.core.platform.account.api.PublicAccount
import de.sambalmueslie.openevent.core.platform.account.api.toPublicAccount
import java.time.LocalDateTime

data class ExternalParticipant(
    val size: Long,
    val status: ParticipantStatus,
    val rank: Int,
    val waitingList: Boolean,
    val author: PublicAccount,
    val timestamp: LocalDateTime,
)


fun Participant.toExternalParticipant(): ExternalParticipant {
    return ExternalParticipant(size, status, rank, waitingList, author.toPublicAccount(), timestamp)
}
