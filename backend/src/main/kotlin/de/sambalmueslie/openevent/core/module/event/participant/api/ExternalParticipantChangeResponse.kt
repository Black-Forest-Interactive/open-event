package de.sambalmueslie.openevent.core.module.event.participant.api

data class ExternalParticipantChangeResponse(
    val participant: ExternalParticipant?,
    val status: ParticipateStatus
) {
    companion object {
        fun failed() = ExternalParticipantChangeResponse(null, ParticipateStatus.FAILED)
    }
}

