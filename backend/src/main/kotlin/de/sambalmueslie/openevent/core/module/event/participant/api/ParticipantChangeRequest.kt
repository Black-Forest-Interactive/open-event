package de.sambalmueslie.openevent.core.module.event.participant.api


import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

class ParticipantChangeRequest(
    val size: Long,
    val note: String,
    val status: ParticipantStatus,
    val rank: Int,
    val waitingList: Boolean,
) : BusinessObjectChangeRequest
