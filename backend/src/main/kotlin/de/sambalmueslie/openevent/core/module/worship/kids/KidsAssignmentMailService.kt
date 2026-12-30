package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDay
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsAssignmentRepository
import de.sambalmueslie.openevent.core.module.worship.kids.notification.KidsAssignmentEntry
import de.sambalmueslie.openevent.core.module.worship.kids.notification.KidsAssignmentNotificationHandler
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.forEachWithTryCatch
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import de.sambalmueslie.openevent.infrastructure.time.utcToLocal
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton
import java.time.LocalTime

@Singleton
class KidsAssignmentMailService(
    private val repository: KidsAssignmentRepository,
    private val service: KidsAssignmentService,
    private val dayService: KidsDayService,
    private val serviceService: KidsServiceService,
    private val kidsGroupService: KidsGroupService,
    private val groupService: GroupCrudService,
    private val appointmentService: AppointmentCrudService,
    private val accountService: AccountCrudService,
    private val moduleService: ModuleService,
    private val notificationHandler: KidsAssignmentNotificationHandler,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val REMINDER_DAYS = 2L
        private val REMINDER_TIME = LocalTime.of(9, 0)
    }

    fun getUnnotified(kidsGroup: KidsGroup): Set<Long> {
        return getNew(kidsGroup).mapNotNull { it.assignment.accountId }.toSet()
    }

    fun notifyAssigned(actor: Account, group: Group, kidsGroup: KidsGroup) {
        if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group ${group.id} is not active")
        val entries = getNew(kidsGroup).filter { repository.markNotified(it.assignment.id, timeProvider.now()) > 0 }
        notificationHandler.handleNotified(actor, group, kidsGroup, entries)
    }

    @Scheduled(cron = "0 5/15 * * * ?")
    fun process() {
        if (moduleService.isEnabled(WorshipModule.KEY) && moduleService.isEnabled(GroupModule.KEY)) remind(accountService.getSystemAccount())
    }

    fun remind(actor: Account) {
        val today = timeProvider.localNow().toLocalDate()
        dayService.getBetween(today, today.plusDays(REMINDER_DAYS)).groupBy { it.groupId }.entries.forEachWithTryCatch { (groupId, days) ->
            val group = groupService.get(groupId)?.takeIf { it.status == GroupStatus.ACTIVE } ?: return@forEachWithTryCatch
            val kidsGroup = kidsGroupService.get(group) ?: return@forEachWithTryCatch
            val entries = getEntries(days).filter { isDue(it) && repository.markReminded(it.assignment.id, timeProvider.now()) > 0 }
            notificationHandler.handleReminded(actor, group, kidsGroup, entries)
        }
    }

    private fun isDue(entry: KidsAssignmentEntry): Boolean {
        val due = entry.day.date.minusDays(REMINDER_DAYS).atTime(REMINDER_TIME)
        val notified = entry.assignment.notified?.utcToLocal()
        return entry.assignment.reminded == null && !timeProvider.localNow().isBefore(due) && notified?.isAfter(due) != true
    }

    private fun getNew(kidsGroup: KidsGroup) = getEntries(dayService.getFrom(kidsGroup, null)).filter { it.assignment.notified == null }

    private fun getEntries(days: List<KidsDay>): List<KidsAssignmentEntry> {
        val services = serviceService.get(days)
        val open = services.values.flatten().filter { appointmentService.isOpen(it.appointment) }
        val assignments = service.get(open)
        val invitations = appointmentService.getInvitations(open.map { it.appointment })
        return days.flatMap { day ->
            services[day.id].orEmpty().flatMap { value ->
                val declined = invitations[value.appointment.id].orEmpty().filter { it.answer == AppointmentAnswer.NO }.map { it.accountId }.toSet()
                assignments[value.appointment.id].orEmpty().filter { it.accountId != null && it.accountId !in declined }.map { KidsAssignmentEntry(it, value, day) }
            }
        }
    }
}
