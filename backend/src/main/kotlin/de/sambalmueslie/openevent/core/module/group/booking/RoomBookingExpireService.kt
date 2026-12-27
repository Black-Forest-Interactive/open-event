package de.sambalmueslie.openevent.core.module.group.booking

import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesCrudService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.forEachWithTryCatch
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton

@Singleton
class RoomBookingExpireService(
    private val bookingService: RoomBookingCrudService,
    private val seriesService: RoomBookingSeriesCrudService,
    private val accountService: AccountCrudService,
    private val moduleService: ModuleService,
) {

    @Scheduled(cron = "0 */15 * * * ?")
    fun expireRequests() {
        if (!moduleService.isEnabled(GroupModule.KEY) || !moduleService.isEnabled(SiteModule.KEY)) return
        val overdue = bookingService.getOverdue()
        if (overdue.isEmpty()) return
        val actor = accountService.getSystemAccount()
        val (single, series) = overdue.partition { it.seriesId == null }
        single.forEachWithTryCatch { bookingService.expire(actor, it) }
        seriesService.getByIds(series.mapNotNull { it.seriesId }.toSet()).forEachWithTryCatch { seriesService.expire(actor, it) }
    }
}
