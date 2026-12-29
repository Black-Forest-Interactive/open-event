package de.sambalmueslie.openevent.core.module.event.participant

import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.db.EventStorage
import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.forEachWithTryCatch
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton

@Singleton
class ExternalParticipantExpireService(
    private val repository: ExternalParticipantRepository,
    private val registrationService: RegistrationCrudService,
    private val eventStorage: EventStorage,
    private val accountService: AccountCrudService,
    private val moduleService: ModuleService,
    private val timeProvider: TimeProvider
) {

    @Scheduled(cron = "0 */5 * * * ?")
    fun detectExpiredExternalParticipants() {
        val timestamp = timeProvider.now()
        val expired = PageableSequence { repository.findByExpiresLessThanEquals(timestamp, it) }.toList()
        expired.forEach { repository.delete(it) }

        val eventIds = expired.filter { it.placesHeld }.map { it.eventId }.toSet()
        if (eventIds.isEmpty() || !moduleService.isEnabled(EventModule.KEY)) return
        val actor = accountService.getSystemAccount()
        registrationService.findByEventIds(eventIds)
            .filter { eventStorage.get(it.eventId)?.status == EventStatus.ACTIVE }
            .forEachWithTryCatch { registrationService.promoteWaitlisted(actor, it) }
    }
}
