package de.sambalmueslie.openevent.core.module.event.participant.api

data class ExternalParticipantConfirmResponse(
    val participant: ExternalParticipant?,
    val status: ParticipateStatus
) {
    companion object {
        fun failed() = ExternalParticipantConfirmResponse(null, ParticipateStatus.FAILED)
    }
}
