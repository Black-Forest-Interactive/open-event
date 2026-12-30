package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentInvitation
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsAbsenceService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsAssignmentMailService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsAssignmentService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsDayReferenceService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsDayService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsGroupService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsPollService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsServiceService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsAssignment
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsAssignmentChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDay
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDayChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDayPlanRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroupChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsPollRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsServiceChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
class KidsGuardService(
    private val service: KidsGroupService,
    private val dayService: KidsDayService,
    private val serviceService: KidsServiceService,
    private val pollService: KidsPollService,
    private val appointmentService: AppointmentCrudService,
    private val assignmentService: KidsAssignmentService,
    private val assignmentMailService: KidsAssignmentMailService,
    private val dayReferenceService: KidsDayReferenceService,
    private val absenceService: KidsAbsenceService,
    private val referenceService: ReferenceCrudService,
    private val responsibilityService: ResponsibilityCrudService,
    private val groupService: GroupCrudService,
    private val memberService: MemberCrudService,
    private val accessService: GroupAccessService,
    private val roomService: RoomCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_READ = "group.read"
        private const val STAFFING_DAYS = 28L
        private val VISIBLE_ANSWERS = setOf(AppointmentAnswer.YES, AppointmentAnswer.MAYBE)
    }

    private val logger = audit.getLogger("APP Kids API")

    private data class Access(val account: Account, val group: Group, val kidsGroup: KidsGroup)

    fun getGroups(auth: Authentication): List<KidsGroupInfo> {
        val account = accountService.find(auth)
        return getReadable(auth, account).map { (group, kidsGroup) -> getInfo(account, group, kidsGroup) }
    }

    fun getStaffing(auth: Authentication): List<KidsStaffingInfo> {
        val account = accountService.find(auth)
        val groups = getReadable(auth, account).map { it.first }
        if (groups.none { isMember(account, it) || accessService.canInvite(account, it) }) return emptyList()
        val groupIds = groups.map { it.id }.toSet()
        val days = dayService.getUpcoming(STAFFING_DAYS).filter { it.groupId in groupIds }.associateBy { it.id }
        val services = serviceService.get(days.values.toList()).values.flatten().sortedBy { it.appointment.start }
        val assignments = assignmentService.get(services)
        val invitations = appointmentService.getInvitations(services.map { it.appointment })
        return services.mapNotNull { service ->
            days[service.dayId]?.let { getStaffingInfo(it, service.appointment, assignments[service.appointment.id].orEmpty(), invitations[service.appointment.id].orEmpty()) }
        }
    }

    private fun getStaffingInfo(day: KidsDay, appointment: Appointment, assignments: List<KidsAssignment>, invitations: List<AppointmentInvitation>): KidsStaffingInfo {
        val answers = invitations.associate { it.accountId to it.answer }
        val assignedIds = assignments.mapNotNull { it.accountId }.toSet()
        return KidsStaffingInfo(
            day.groupId,
            day.id,
            day.date,
            appointment.id,
            appointment.start,
            appointment.status,
            appointment.needed,
            assignments.filter { answers[it.accountId] != AppointmentAnswer.NO }.sumOf { it.amount },
            answers.count { (accountId, answer) -> answer == AppointmentAnswer.YES && accountId !in assignedIds },
        )
    }

    private fun getReadable(auth: Authentication, account: Account): List<Pair<Group, KidsGroup>> {
        val kidsGroups = service.getAll()
        val groups = groupService.getByIds(kidsGroups.map { it.groupId }.toSet()).associateBy { it.id }
        return kidsGroups.mapNotNull { kidsGroup ->
            val group = groups[kidsGroup.groupId]?.takeIf { it.status == GroupStatus.ACTIVE && service.get(it) != null } ?: return@mapNotNull null
            if (accessService.isReadable(account, group, canReadAll(auth))) group to kidsGroup else null
        }
    }

    fun getGroup(auth: Authentication, id: Long): KidsGroupInfo? {
        val (group, account) = getReadable(auth, id) ?: return null
        return service.get(group)?.let { getInfo(account, group, it) }
    }

    fun updateGroup(auth: Authentication, id: Long, request: KidsGroupChangeRequest): KidsGroupInfo? {
        val (group, account) = getReadable(auth, id) ?: return null
        checkManage(account, group)
        val result = logger.traceAction(auth, AuditAction.KIDS_GROUP_CHANGED, id.toString(), request) { service.update(group, request) }
        return result?.let { getInfo(account, group, it) }
    }

    fun getDays(auth: Authentication, id: Long, from: LocalDate?): List<KidsDayInfo>? {
        val access = getMember(auth, id) ?: return null
        return getInfo(dayService.getFrom(access.kidsGroup, from), accessService.canInvite(access.account, access.group))
    }

    fun getDay(auth: Authentication, id: Long, dayId: Long): KidsDayInfo? {
        val access = getMember(auth, id) ?: return null
        return dayService.get(access.kidsGroup, dayId)?.let { getInfo(it, accessService.canInvite(access.account, access.group)) }
    }

    fun planDays(auth: Authentication, id: Long, request: KidsDayPlanRequest): List<KidsDayInfo>? {
        val access = getManaged(auth, id) ?: return null
        val result = logger.traceAction(auth, AuditAction.KIDS_DAY_ADDED, id.toString(), request) { dayService.plan(access.account, access.group, access.kidsGroup, request) }
        return result?.let { getInfo(it, true) }
    }

    fun updateDay(auth: Authentication, id: Long, dayId: Long, request: KidsDayChangeRequest): KidsDayInfo? =
        withDay(auth, id, dayId) { _, day ->
            logger.traceAction(auth, AuditAction.KIDS_DAY_CHANGED, dayId.toString(), request) { dayService.update(day, request) }?.let { getInfo(it, true) }
        }

    fun setCanceled(auth: Authentication, id: Long, dayId: Long, canceled: Boolean): KidsDayInfo? =
        withDay(auth, id, dayId) { access, day ->
            logger.traceAction(auth, AuditAction.KIDS_DAY_CANCELED, dayId.toString(), canceled) { dayService.setCanceled(access.account, access.group, day, canceled) }?.let { getInfo(it, true) }
        }

    fun deleteDay(auth: Authentication, id: Long, dayId: Long): KidsDayInfo? =
        withDay(auth, id, dayId) { access, day ->
            val info = getInfo(day)
            logger.traceAction(auth, AuditAction.KIDS_DAY_REMOVED, dayId.toString()) { dayService.delete(access.account, day) }?.let { info }
        }

    fun addService(auth: Authentication, id: Long, dayId: Long, request: KidsServiceChangeRequest): KidsServiceInfo? =
        withDay(auth, id, dayId) { access, day ->
            logger.traceAction(auth, AuditAction.KIDS_SERVICE_ADDED, dayId.toString(), request) { serviceService.add(access.account, access.group, day, request) }?.let { getInfo(it) }
        }

    fun updateService(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, request: KidsServiceChangeRequest): KidsServiceInfo? =
        withService(auth, id, dayId, appointmentId) { access, day, value ->
            logger.traceAction(auth, AuditAction.KIDS_SERVICE_CHANGED, appointmentId.toString(), request) { serviceService.update(access.account, access.group, day, value, request) }
        }

    fun cancelService(auth: Authentication, id: Long, dayId: Long, appointmentId: Long): KidsServiceInfo? =
        withService(auth, id, dayId, appointmentId) { access, _, value ->
            logger.traceAction(auth, AuditAction.KIDS_SERVICE_CANCELED, appointmentId.toString()) { serviceService.cancel(access.account, value) }
        }

    fun setChildren(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, children: Int?): KidsServiceInfo? {
        val access = getMember(auth, id) ?: return null
        val value = dayService.get(access.kidsGroup, dayId)?.let { serviceService.get(it, appointmentId) } ?: return null
        val result = logger.traceAction(auth, AuditAction.KIDS_SERVICE_CHILDREN_CHANGED, appointmentId.toString(), children ?: "") { serviceService.setChildren(value, children) }
        return result?.let { getInfo(it) }
    }

    fun getCandidates(auth: Authentication, id: Long, dayId: Long, appointmentId: Long): List<KidsPollAnswerInfo>? =
        withDay(auth, id, dayId) { access, day ->
            val service = serviceService.get(day, appointmentId) ?: return@withDay null
            val answers = appointmentService.getInvitations(service.appointment).associate { it.accountId to it.answer }
            val assigned = assignmentService.get(service).mapNotNull { it.accountId }.toSet()
            val memberIds = memberService.get(access.group).filter { it.status == MemberStatus.ACTIVE }.map { it.accountId }.toSet()
            val absent = absenceService.get(listOf(service.appointment), memberIds)[appointmentId].orEmpty()
            getAccounts(memberIds)
                .map { (accountId, info) -> KidsPollAnswerInfo(info, answers[accountId] ?: AppointmentAnswer.OPEN, accountId in assigned, accountId in absent) }
                .sortedBy { it.account.getTitle().lowercase() }
        }

    fun addAssignment(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, request: KidsAssignmentChangeRequest): KidsServiceInfo? =
        withService(auth, id, dayId, appointmentId) { access, _, value ->
            logger.traceAction(auth, AuditAction.KIDS_ASSIGNMENT_ADDED, appointmentId.toString(), request) { assignmentService.create(access.account, access.group, access.kidsGroup, value, request) }?.let { value }
        }

    fun removeAssignment(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, assignmentId: Long): KidsServiceInfo? =
        withService(auth, id, dayId, appointmentId) { _, _, value ->
            logger.traceAction(auth, AuditAction.KIDS_ASSIGNMENT_REMOVED, appointmentId.toString(), assignmentId) { assignmentService.delete(value, assignmentId) }?.let { value }
        }

    fun notifyAssigned(auth: Authentication, id: Long): KidsPollInfo? {
        val access = getManaged(auth, id) ?: return null
        logger.traceAction(auth, AuditAction.KIDS_ASSIGNMENT_NOTIFIED, id.toString()) { assignmentMailService.notifyAssigned(access.account, access.group, access.kidsGroup) }
        return getPollInfo(access)
    }

    fun getPoll(auth: Authentication, id: Long): KidsPollInfo? {
        return getMember(auth, id)?.let { getPollInfo(it) }
    }

    fun startPoll(auth: Authentication, id: Long, request: KidsPollRequest): KidsPollInfo? {
        val access = getManaged(auth, id) ?: return null
        logger.traceAction(auth, AuditAction.KIDS_POLL_STARTED, id.toString(), request) { pollService.start(access.account, access.group, access.kidsGroup, request) }
        return getPollInfo(access)
    }

    fun askOpen(auth: Authentication, id: Long): KidsPollInfo? {
        val access = getManaged(auth, id) ?: return null
        logger.traceAction(auth, AuditAction.KIDS_POLL_REMINDED, id.toString()) { pollService.ask(access.account, access.group, access.kidsGroup) }
        return getPollInfo(access)
    }

    fun addReference(auth: Authentication, id: Long, dayId: Long, request: ReferenceChangeRequest): Reference? =
        withDay(auth, id, dayId) { access, day ->
            logger.traceAction(auth, AuditAction.KIDS_DAY_REFERENCE_ADDED, dayId.toString(), request) { dayReferenceService.create(access.account, day, request) }
        }

    fun sortReferences(auth: Authentication, id: Long, dayId: Long, referenceIds: List<Long>): List<Reference>? =
        withDay(auth, id, dayId) { _, day ->
            logger.traceAction(auth, AuditAction.KIDS_DAY_REFERENCE_CHANGED, dayId.toString(), referenceIds) { dayReferenceService.sort(day, referenceIds) }
        }

    fun updateReference(auth: Authentication, id: Long, dayId: Long, referenceId: Long, request: ReferenceChangeRequest): Reference? =
        withDay(auth, id, dayId) { access, day ->
            val reference = dayReferenceService.get(day, referenceId) ?: return@withDay null
            logger.traceAction(auth, AuditAction.KIDS_DAY_REFERENCE_CHANGED, dayId.toString(), request) { referenceService.update(access.account, reference.id, request) }
        }

    fun removeReference(auth: Authentication, id: Long, dayId: Long, referenceId: Long): Reference? =
        withDay(auth, id, dayId) { access, day ->
            val reference = dayReferenceService.get(day, referenceId) ?: return@withDay null
            logger.traceAction(auth, AuditAction.KIDS_DAY_REFERENCE_REMOVED, dayId.toString(), referenceId) { referenceService.delete(access.account, reference.id) }
        }

    private fun <T> withDay(auth: Authentication, id: Long, dayId: Long, action: (Access, KidsDay) -> T?): T? {
        val access = getManaged(auth, id) ?: return null
        val day = dayService.get(access.kidsGroup, dayId) ?: return null
        return action(access, day)
    }

    private fun withService(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, action: (Access, KidsDay, KidsService) -> KidsService?): KidsServiceInfo? =
        withDay(auth, id, dayId) { access, day ->
            val value = serviceService.get(day, appointmentId) ?: return@withDay null
            action(access, day, value)?.let { getInfo(it, true) }
        }

    private fun getInfo(account: Account, group: Group, kidsGroup: KidsGroup): KidsGroupInfo {
        val responsibilities = responsibilityService.getByIds(kidsGroup.responsibilityIds.toSet()).associateBy { it.id }
        val room = kidsGroup.roomId?.let { roomService.get(it) }?.let { KidsRoomInfo(it.id, it.name, it.label) }
        val canManage = accessService.canInvite(account, group)
        val member = isMember(account, group)
        val next = if (canManage || member) dayService.getFrom(kidsGroup, null).firstOrNull() else null
        return KidsGroupInfo(
            group.id,
            group.title,
            kidsGroup.minAge,
            kidsGroup.maxAge,
            room,
            kidsGroup.responsibilityIds.mapNotNull { responsibilities[it] },
            next?.let { getInfo(it) },
            member,
            canManage || member,
            canManage,
        )
    }

    private fun getInfo(day: KidsDay, canManage: Boolean = false): KidsDayInfo = getInfo(listOf(day), canManage).first()

    private fun getInfo(days: List<KidsDay>, canManage: Boolean): List<KidsDayInfo> {
        val services = serviceService.get(days)
        val infos = getServiceInfo(services.values.flatten(), canManage).groupBy({ it.first }, { it.second })
        val references = dayReferenceService.get(days)
        return days.map { day ->
            KidsDayInfo(day.id, day.date, day.theme, day.program, day.note, day.canceled, infos[day.id].orEmpty(), references[day.id].orEmpty())
        }
    }

    private fun getInfo(value: KidsService, canManage: Boolean = false): KidsServiceInfo = getServiceInfo(listOf(value), canManage).first().second

    private fun getServiceInfo(services: List<KidsService>, canManage: Boolean): List<Pair<Long, KidsServiceInfo>> {
        val assignments = assignmentService.get(services)
        val assigned = assignments.values.flatten()
        val accountIds = assigned.mapNotNull { it.accountId }.toSet()
        val accounts = getAccounts(accountIds)
        val absences = if (canManage) absenceService.get(services.map { it.appointment }, accountIds) else emptyMap()
        val responsibilities = responsibilityService.getByIds(assigned.mapNotNull { it.responsibilityId }.toSet()).associateBy { it.id }
        val invitations = if (assigned.isEmpty()) emptyMap() else appointmentService.getInvitations(services.map { it.appointment })
        return services.map { service ->
            val appointment = service.appointment
            val declined = invitations[appointment.id].orEmpty().filter { it.answer == AppointmentAnswer.NO }.map { it.accountId }.toSet()
            val absent = absences[appointment.id].orEmpty()
            val infos = assignments[appointment.id].orEmpty().map {
                KidsAssignmentInfo(it.id, responsibilities[it.responsibilityId], accounts[it.accountId], it.name, it.amount, it.accountId in declined, it.accountId == null || it.notified != null, it.accountId in absent)
            }
            service.dayId to KidsServiceInfo(appointment.id, appointment.start, appointment.finish, appointment.needed, appointment.status, service.children, infos)
        }
    }

    private fun getAccounts(ids: Set<Long>): Map<Long, AccountInfo> {
        return ids.mapNotNull { accountService.get(it) }.associate { it.id to accountService.getInfo(it).copy(email = "") }
    }

    private fun getPollInfo(access: Access): KidsPollInfo {
        val (account, group, kidsGroup) = access
        val canManage = accessService.canInvite(account, group)
        val days = dayService.getFrom(kidsGroup, null).associateBy { it.id }
        val services = serviceService.get(days.values.toList()).values.flatten().filter { it.appointment.status == AppointmentStatus.ACTIVE }.sortedBy { it.appointment.start }
        val invitations = appointmentService.getInvitations(services.map { it.appointment })
        val accounts = getAccounts(invitations.values.flatten().map { it.accountId }.toSet())
        val assignments = assignmentService.get(services).mapValues { (_, value) -> value.mapNotNull { it.accountId }.toSet() }
        val absences = absenceService.get(services.map { it.appointment }, accounts.keys)
        val infos = services.mapNotNull { service ->
            days[service.dayId]?.let { getPollInfo(account, it, service.appointment, invitations[service.appointment.id].orEmpty(), accounts, assignments[service.appointment.id].orEmpty(), absences[service.appointment.id].orEmpty(), canManage) }
        }
        val open = services.map { it.appointment }.filter { appointmentService.isOpen(it) }.flatMap { invitations[it.id].orEmpty() }.filter { it.accountId !in absences[it.appointmentId].orEmpty() }
        val askable = if (canManage) appointmentService.getAskable(open).map { it.accountId }.toSet() - account.id else emptySet()
        val unnotified = if (canManage) assignmentMailService.getUnnotified(kidsGroup) else emptySet()
        return KidsPollInfo(group.title, infos, askable.size, unnotified.size, canManage)
    }

    private fun getPollInfo(account: Account, day: KidsDay, appointment: Appointment, invitations: List<AppointmentInvitation>, accounts: Map<Long, AccountInfo>, assigned: Set<Long>, absent: Set<Long>, canManage: Boolean): KidsPollServiceInfo? {
        val own = invitations.find { it.accountId == account.id }
        if (own == null && !canManage) return null
        val answers = invitations.filter { canManage || it.answer in VISIBLE_ANSWERS }
            .mapNotNull { invitation -> accounts[invitation.accountId]?.let { KidsPollAnswerInfo(it, invitation.answer, invitation.accountId in assigned, canManage && invitation.accountId in absent) } }
            .sortedBy { it.account.getTitle().lowercase() }
        return KidsPollServiceInfo(
            day.id,
            day.date,
            day.theme,
            appointment.id,
            appointment.start,
            appointment.finish,
            appointment.needed,
            appointment.respondUntil,
            own?.answer,
            own != null && appointmentService.isOpen(appointment),
            account.id in assigned,
            account.id in absent,
            invitations.isNotEmpty(),
            answers,
        )
    }

    private fun getReadable(auth: Authentication, id: Long): Pair<Group, Account>? {
        val group = groupService.get(id) ?: return null
        val account = accountService.find(auth)
        return if (accessService.isReadable(account, group, canReadAll(auth))) Pair(group, account) else null
    }

    private fun getMember(auth: Authentication, id: Long): Access? {
        val (group, account) = getReadable(auth, id) ?: return null
        if (!isMember(account, group) && !accessService.canInvite(account, group)) throw IllegalAccessException("Only active members can access the plan of group $id")
        return service.get(group)?.let { Access(account, group, it) }
    }

    private fun getManaged(auth: Authentication, id: Long): Access? {
        val (group, account) = getReadable(auth, id) ?: return null
        checkManage(account, group)
        return service.get(group)?.let { Access(account, group, it) }
    }

    private fun checkManage(account: Account, group: Group) {
        if (!accessService.canInvite(account, group)) throw IllegalAccessException("You are not allowed to manage the plan of group ${group.id}")
    }

    private fun isMember(account: Account, group: Group) = memberService.findByAccount(group, account)?.status == MemberStatus.ACTIVE

    private fun canReadAll(auth: Authentication) = PERMISSION_READ in auth.getRealmRoles()
}
