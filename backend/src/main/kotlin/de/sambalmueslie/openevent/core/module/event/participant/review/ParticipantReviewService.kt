package de.sambalmueslie.openevent.core.module.event.participant.review

import de.sambalmueslie.openevent.common.findByIdOrNull
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.http.uri.UriBuilder
import jakarta.inject.Singleton

@Singleton
class ParticipantReviewService(
    private val repository: ParticipantRepository,
    private val registrationService: RegistrationCrudService,
    private val eventService: EventCrudService,
    private val accountService: AccountCrudService,
    private val settingsService: SettingsService,
    private val timeProvider: TimeProvider,
) {

    fun createLink(participant: Participant): String? {
        val url = settingsService.getShareUrl().ifBlank { return null }
        val token = repository.findByIdOrNull(participant.id)?.reviewToken ?: return null
        return UriBuilder.of(url).path("participant").path(token).toString()
    }

    fun get(token: String): ParticipantReview? {
        val data = repository.findByReviewToken(token) ?: return null
        val registration = registrationService.get(data.registrationId) ?: return null
        val event = eventService.get(registration.eventId) ?: return null
        val owner = accountService.get(event.owner.id)?.takeIf { it.status != AccountStatus.DISABLED } ?: return null
        val participant = registrationService.getParticipants(registration.id).find { it.id == data.id } ?: return null
        val decidable = participant.trust == ParticipantTrust.OPEN && event.status == EventStatus.ACTIVE && event.finish.isAfter(timeProvider.now())
        return ParticipantReview(owner, event, registration, participant, decidable)
    }

    fun decide(review: ParticipantReview, trust: ParticipantTrust): Participant? {
        if (!review.decidable) return review.participant
        return registrationService.setTrust(review.owner, review.registration.id, review.participant.id, trust)
    }

    fun reject(review: ParticipantReview): Boolean {
        if (!review.decidable) return false
        return registrationService.removeParticipant(review.owner, review.registration.id, review.participant.id) != null
    }

    fun acceptOpen(actor: Account, account: Account) {
        repository.findByAccountIdAndTrust(account.id, ParticipantTrust.OPEN)
            .forEach { registrationService.setTrust(actor, it.registrationId, it.id, ParticipantTrust.ACCEPTED) }
    }

    fun getKnownBy(account: Account): List<AccountInfo> {
        return repository.findByAccountIdAndTrust(account.id, ParticipantTrust.KNOWN)
            .mapNotNull { registrationService.get(it.registrationId) }
            .mapNotNull { eventService.get(it.eventId)?.owner }
            .distinctBy { it.id }
    }
}
