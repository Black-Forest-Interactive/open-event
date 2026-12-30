package de.sambalmueslie.openevent.core.platform.account

import de.sambalmueslie.openevent.forEachWithTryCatch
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton

@Singleton
class AccountInactiveJob(
    private val service: AccountCrudService,
    private val settingsService: SettingsService,
    private val timeProvider: TimeProvider,
) {

    @Scheduled(cron = "0 45 3 * * ?")
    fun process() {
        val limit = timeProvider.now().minusDays(settingsService.getAccountInactiveDays())
        val actor = service.getSystemAccount()
        service.getUnusedSince(limit).forEachWithTryCatch { service.setInactive(actor, it.id) }
    }
}
