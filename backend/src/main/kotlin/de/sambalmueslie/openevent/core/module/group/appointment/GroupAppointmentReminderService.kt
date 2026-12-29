package de.sambalmueslie.openevent.core.module.group.appointment

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton

@Singleton
class GroupAppointmentReminderService(
    private val appointmentService: AppointmentCrudService,
    private val accountService: AccountCrudService,
    private val moduleService: ModuleService,
) {

    @Scheduled(cron = "0 */15 * * * ?")
    fun process() {
        if (!moduleService.isEnabled(GroupModule.KEY)) return
        val actor = accountService.getSystemAccount()
        appointmentService.remind(actor)
        appointmentService.askAgain(actor)
    }
}
