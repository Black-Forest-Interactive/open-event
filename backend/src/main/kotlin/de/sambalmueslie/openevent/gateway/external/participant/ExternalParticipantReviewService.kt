package de.sambalmueslie.openevent.gateway.external.participant

import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.participant.review.ParticipantReview
import de.sambalmueslie.openevent.core.module.event.participant.review.ParticipantReviewService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import jakarta.inject.Singleton

@Singleton
class ExternalParticipantReviewService(
    private val service: ParticipantReviewService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    private val logger = audit.getLogger("EXTERNAL Participant API")

    fun get(token: String): PublicParticipantReview? = service.get(token)?.let { convert(it) }

    fun setTrust(token: String, value: ParticipantTrust): PublicParticipantReview? {
        val review = service.get(token) ?: return null
        val result = service.decide(review, value) ?: return null
        if (review.decidable) trace(review, AuditAction.REGISTRATION_PARTICIPANT_TRUSTED, value)
        return get(token) ?: convert(review.copy(participant = result, decidable = false))
    }

    fun reject(token: String): PublicParticipantReview? {
        val review = service.get(token) ?: return null
        if (!service.reject(review)) return convert(review)
        trace(review, AuditAction.REGISTRATION_PARTICIPANT_REMOVED, "")
        return convert(review.copy(decidable = false)).copy(status = PublicParticipantReviewStatus.REJECTED)
    }

    private fun trace(review: ParticipantReview, action: AuditAction, value: Any) {
        val actor = accountService.getInfo(review.owner)
        logger.trace(actor.email.ifBlank { actor.name }, action, review.participant.id.toString(), value)
    }

    private fun convert(review: ParticipantReview): PublicParticipantReview {
        val participant = review.participant
        return PublicParticipantReview(
            review.event.title,
            review.event.start,
            review.event.finish,
            participant.author.getTitle(),
            participant.author.email,
            participant.size,
            participant.note,
            participant.waitingList,
            PublicParticipantReviewStatus.valueOf(participant.trust.name),
            review.decidable,
        )
    }
}
