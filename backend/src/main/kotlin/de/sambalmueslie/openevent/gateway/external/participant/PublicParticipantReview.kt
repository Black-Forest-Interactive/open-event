package de.sambalmueslie.openevent.gateway.external.participant

import java.time.LocalDateTime

data class PublicParticipantReview(
    val title: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val name: String,
    val email: String,
    val size: Long,
    val note: String,
    val waitingList: Boolean,
    val status: PublicParticipantReviewStatus,
    val decidable: Boolean,
)
