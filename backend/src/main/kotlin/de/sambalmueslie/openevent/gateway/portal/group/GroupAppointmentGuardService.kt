package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentInvitation
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentRoomService
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentService
import de.sambalmueslie.openevent.core.module.group.appointment.GroupLineupService
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.module.group.assignment.GroupAssignmentService
import de.sambalmueslie.openevent.core.module.group.assignment.api.GroupAssignmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.task.GroupTaskService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.kids.KidsServiceService
import de.sambalmueslie.openevent.core.module.worship.service.WorshipService
import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import de.sambalmueslie.openevent.core.module.worship.song.program.ProgramService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class GroupAppointmentGuardService(
    private val service: GroupAppointmentService,
    private val appointmentService: AppointmentCrudService,
    private val appointmentRoomService: GroupAppointmentRoomService,
    private val kidsService: KidsServiceService,
    private val groupService: GroupCrudService,
    private val accessService: GroupAccessService,
    private val roomService: RoomCrudService,
    private val programService: ProgramService,
    private val worshipService: WorshipService,
    private val timeProvider: TimeProvider,
    private val taskService: GroupTaskService,
    private val assignmentService: GroupAssignmentService,
    private val lineupService: GroupLineupService,
    private val memberService: MemberCrudService,
    private val responsibilityService: ResponsibilityCrudService,
    private val accountService: AccountCrudService,
    private val moduleService: ModuleService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_READ = "group.read"
    }

    private data class Lineup(val tasks: List<GroupAppointmentTaskInfo>, val unassigned: List<GroupAppointmentPersonInfo>)

    private val logger = audit.getLogger("APP Group Appointment API")

    fun getAppointments(auth: Authentication, id: Long): List<GroupAppointmentInfo>? {
        val (group, account) = getReadable(auth, id) ?: return null
        return getOwnPlanned(account, group, service.getUpcoming(group))
    }

    fun getLineups(auth: Authentication): List<GroupLineupInfo> {
        val account = accountService.find(auth)
        return lineupService.getTeams(account, canReadAll(auth)).map { group ->
            val members = memberService.get(group).filter { it.status == MemberStatus.ACTIVE }
            GroupLineupInfo(
                group.id,
                group.title,
                members.filter { it.role == MemberRole.LEADER }.mapNotNull { getAccountInfo(it.accountId) },
                members.size,
                accessService.canInvite(account, group),
                accessService.canMail(account, group),
                getOwnPlanned(account, group, lineupService.getAppointments(group)),
            )
        }
    }

    private fun getOwnPlanned(account: Account, group: Group, appointments: List<GroupAppointment>): List<GroupAppointmentInfo> {
        val planned = kidsService.getAppointmentIds(appointments.map { it.appointment.id }.toSet())
        return getInfo(account, group, appointments.filter { it.appointment.id !in planned })
    }

    fun getServices(auth: Authentication, id: Long): List<GroupAppointmentServiceInfo>? {
        val (group, _) = getManaged(auth, id) ?: return null
        if (!isWorshipEnabled()) return emptyList()
        val site = groupService.getSite(group) ?: return emptyList()
        return worshipService.getFrom(setOf(site.siteId), timeProvider.localNow().toLocalDate()).filter { it.status == WorshipStatus.ACTIVE }.map { GroupAppointmentServiceInfo.create(it) }
    }

    private fun isWorshipEnabled() = moduleService.isEnabled(WorshipModule.KEY) && moduleService.isEnabled(SiteModule.KEY)

    private fun checkService(group: Group, request: GroupAppointmentChangeRequest) {
        val serviceId = request.serviceId ?: return
        val worship = worshipService.get(serviceId)?.takeIf { isWorshipEnabled() && it.status == WorshipStatus.ACTIVE }
        if (worship == null || worship.siteId != groupService.getSite(group)?.siteId) throw InvalidRequestException("Cannot find service $serviceId")
    }

    fun getAnswers(auth: Authentication, id: Long, appointmentId: Long): List<GroupAppointmentAnswerInfo>? {
        val (group, _) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        return appointmentService.getInvitations(appointment.appointment)
            .mapNotNull { invitation -> getAccountInfo(invitation.accountId)?.let { GroupAppointmentAnswerInfo(it, invitation.answer, invitation.answered) } }
            .sortedBy { it.account.getTitle().lowercase() }
    }

    fun create(auth: Authentication, id: Long, request: GroupAppointmentChangeRequest): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        checkService(group, request)
        val result = logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_ADDED, id.toString(), request) { service.create(account, group, request) }
        return result?.let { getInfo(account, group, it) }
    }

    fun update(auth: Authentication, id: Long, appointmentId: Long, request: GroupAppointmentChangeRequest): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        val change = if (isWorshipEnabled()) request else request.copy(serviceId = appointment.serviceId)
        if (change.serviceId != appointment.serviceId) checkService(group, change)
        val result = logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_CHANGED, appointmentId.toString(), change) { service.update(account, group, appointment, change) }
        return result?.let { getInfo(account, group, it) }
    }

    fun cancel(auth: Authentication, id: Long, appointmentId: Long): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        val result = logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_CANCELED, appointmentId.toString()) { service.cancel(account, appointment) }
        return result?.let { getInfo(account, group, it) }
    }

    fun askOpen(auth: Authentication, id: Long, appointmentId: Long): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_REMINDED, appointmentId.toString()) { appointmentService.ask(account, appointmentId) }
        return getInfo(account, group, appointment)
    }

    fun answer(auth: Authentication, id: Long, appointmentId: Long, request: AppointmentAnswerRequest): GroupAppointmentInfo? {
        val (group, account) = getReadable(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_ANSWERED, appointmentId.toString(), request) { appointmentService.answer(account, appointmentId, request) } ?: return null
        return getInfo(account, group, appointment)
    }

    fun assign(auth: Authentication, id: Long, appointmentId: Long, requests: List<GroupAssignmentChangeRequest>): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_ASSIGNED, appointmentId.toString(), requests) { service.assign(account, appointment, requests) }
        return getInfo(account, group, appointment)
    }

    private fun getInfo(account: Account, group: Group, appointment: GroupAppointment): GroupAppointmentInfo? {
        return getInfo(account, group, listOf(appointment)).firstOrNull()
    }

    private fun getInfo(account: Account, group: Group, appointments: List<GroupAppointment>): List<GroupAppointmentInfo> {
        val canManage = accessService.canInvite(account, group)
        val invitations = appointmentService.getInvitations(appointments.map { it.appointment })
        val services = (if (isWorshipEnabled()) worshipService.getByIds(appointments.mapNotNull { it.serviceId }.toSet()) else emptyList()).associateBy { it.id }
        val songs = programService.countSongs(services.keys)
        val lineups = getLineups(group, appointments, invitations, canManage)
        return appointments.mapNotNull { getInfo(account, it, invitations[it.appointment.id].orEmpty(), services[it.serviceId], songs[it.serviceId] ?: 0, lineups[it.appointment.id], canManage) }
    }

    private fun getInfo(account: Account, value: GroupAppointment, invitations: List<AppointmentInvitation>, worship: Worship?, songs: Int, lineup: Lineup?, canManage: Boolean): GroupAppointmentInfo? {
        val own = invitations.find { it.accountId == account.id }
        if (own == null && !canManage) return null
        val appointment = value.appointment
        val open = appointmentService.isOpen(appointment)
        return GroupAppointmentInfo(
            appointment.id,
            value.groupId,
            appointment.title,
            appointment.message,
            appointment.start,
            appointment.finish,
            appointment.location,
            getRoom(value),
            appointment.needed,
            appointment.respondUntil,
            appointment.maybeAllowed,
            appointment.askAgain,
            appointment.reminder,
            appointment.status,
            getAccountInfo(appointment.accountId),
            value.type,
            value.allMembers,
            invitations.count { it.answer == AppointmentAnswer.YES },
            invitations.count { it.answer == AppointmentAnswer.MAYBE },
            invitations.count { it.answer == AppointmentAnswer.NO },
            invitations.count { it.answer == AppointmentAnswer.OPEN },
            if (canManage && open) appointmentService.getAskable(invitations).count { it.accountId != account.id } else 0,
            own?.answer,
            own?.reminder,
            worship?.let { GroupAppointmentServiceInfo.create(it) },
            songs,
            lineup?.tasks.orEmpty(),
            lineup?.unassigned.orEmpty(),
            own != null && open,
            canManage && open,
        )
    }

    private fun getLineups(group: Group, appointments: List<GroupAppointment>, invitations: Map<Long, List<AppointmentInvitation>>, canManage: Boolean): Map<Long, Lineup> {
        val services = appointments.filter { it.type == GroupAppointmentType.SERVICE }.map { it.appointment.id }.toSet()
        val tasks = if (services.isEmpty()) emptyList() else taskService.get(group.id)
        if (tasks.isEmpty()) return emptyMap()
        val responsibilities = responsibilityService.getByIds(tasks.map { it.responsibilityId }.toSet()).associateBy { it.id }
        val assignments = assignmentService.get(services)
        val accounts = services.flatMap { invitations[it].orEmpty() }.map { it.accountId }.toSet().mapNotNull { getAccountInfo(it) }.associateBy { it.id }
        return services.associateWith { id ->
            val people = invitations[id].orEmpty().mapNotNull { invitation -> accounts[invitation.accountId]?.let { GroupAppointmentPersonInfo(it, invitation.answer) } }
                .sortedBy { it.account.getTitle().lowercase() }
            val assigned = assignments[id].orEmpty().groupBy({ it.responsibilityId }, { it.accountId })
            val infos = tasks.mapNotNull { task ->
                val responsibility = responsibilities[task.responsibilityId] ?: return@mapNotNull null
                val accountIds = assigned[task.responsibilityId].orEmpty().toSet()
                val matching = people.filter { it.account.id in accountIds }
                GroupAppointmentTaskInfo(responsibility, task.needed, matching.count { it.answer == AppointmentAnswer.YES }, matching)
            }
            val assignedIds = assigned.values.flatten().toSet()
            Lineup(infos, if (canManage) people.filter { it.account.id !in assignedIds } else emptyList())
        }
    }

    private fun getRoom(appointment: GroupAppointment): GroupAppointmentRoomInfo? {
        val booking = appointmentRoomService.get(appointment) ?: return null
        return roomService.get(booking.roomId)?.let { GroupAppointmentRoomInfo(it.id, it.name, it.label, booking.id, booking.status) }
    }

    private fun getAccountInfo(accountId: Long): AccountInfo? {
        return accountService.getById(accountId)?.let { accountService.getInfo(it).copy(email = "") }
    }

    private fun getReadable(auth: Authentication, id: Long): Pair<Group, Account>? {
        val group = groupService.get(id) ?: return null
        val account = accountService.find(auth)
        return if (accessService.isReadable(account, group, canReadAll(auth))) Pair(group, account) else null
    }

    private fun getManaged(auth: Authentication, id: Long): Pair<Group, Account>? {
        val (group, account) = getReadable(auth, id) ?: return null
        if (!accessService.canInvite(account, group)) throw IllegalAccessException("You are not allowed to manage the appointments of group $id")
        return Pair(group, account)
    }

    private fun canReadAll(auth: Authentication) = PERMISSION_READ in auth.getRealmRoles()
}
