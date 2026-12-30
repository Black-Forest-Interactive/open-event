package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentService
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.task.GroupTaskService
import de.sambalmueslie.openevent.core.module.group.task.api.GroupTask
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class GroupTaskGuardService(
    private val service: GroupTaskService,
    private val appointmentService: GroupAppointmentService,
    private val responsibilityService: ResponsibilityCrudService,
    private val groupService: GroupCrudService,
    private val memberService: MemberCrudService,
    private val accessService: GroupAccessService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_READ = "group.read"
    }

    private val logger = audit.getLogger("APP Group Task API")

    fun getTasks(auth: Authentication, id: Long): List<GroupTaskInfo>? {
        val (group, canManage, isMember) = getAccess(auth, id) ?: return null
        if (!canManage && !isMember) throw IllegalAccessException("Only active members can access the tasks of group $id")
        return getInfo(service.get(group.id))
    }

    fun setTasks(auth: Authentication, id: Long, tasks: List<GroupTask>): List<GroupTaskInfo>? {
        val (group, canManage) = getAccess(auth, id) ?: return null
        if (!canManage) throw IllegalAccessException("You are not allowed to manage the tasks of group $id")
        return logger.traceAction(auth, AuditAction.GROUP_TASKS_CHANGED, id.toString(), tasks) { appointmentService.setTasks(group, tasks) }?.let { getInfo(it) }
    }

    private fun getInfo(tasks: List<GroupTask>): List<GroupTaskInfo> {
        val responsibilities = responsibilityService.getByIds(tasks.map { it.responsibilityId }.toSet()).associateBy { it.id }
        return tasks.mapNotNull { task -> responsibilities[task.responsibilityId]?.let { GroupTaskInfo(it, task.needed) } }
    }

    private fun getAccess(auth: Authentication, id: Long): Triple<Group, Boolean, Boolean>? {
        val group = groupService.get(id) ?: return null
        val account = accountService.find(auth)
        if (!accessService.isReadable(account, group, PERMISSION_READ in auth.getRealmRoles())) return null
        return Triple(group, accessService.canInvite(account, group), memberService.findByAccount(group, account)?.status == MemberStatus.ACTIVE)
    }
}
