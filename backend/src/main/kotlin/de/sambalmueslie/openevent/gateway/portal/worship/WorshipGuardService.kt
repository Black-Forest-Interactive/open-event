package de.sambalmueslie.openevent.gateway.portal.worship

import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentService
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.service.WorshipAccessService
import de.sambalmueslie.openevent.core.module.worship.service.WorshipExcelExporter
import de.sambalmueslie.openevent.core.module.worship.service.WorshipMailService
import de.sambalmueslie.openevent.core.module.worship.service.WorshipPlanService
import de.sambalmueslie.openevent.core.module.worship.service.WorshipService
import de.sambalmueslie.openevent.core.module.worship.service.WorshipSettingsService
import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipAccess
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipChangeRequest
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipSettings
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import de.sambalmueslie.openevent.core.module.worship.song.SongAccessService
import de.sambalmueslie.openevent.core.module.worship.song.SongReferenceService
import de.sambalmueslie.openevent.core.module.worship.song.program.ProgramService
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItem
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItemChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import de.sambalmueslie.openevent.infrastructure.time.utcToLocal
import io.micronaut.http.MediaType
import io.micronaut.http.server.types.files.StreamedFile
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
class WorshipGuardService(
    private val service: WorshipService,
    private val planService: WorshipPlanService,
    private val programService: ProgramService,
    private val settingsService: WorshipSettingsService,
    private val mailService: WorshipMailService,
    private val exporter: WorshipExcelExporter,
    private val pdfExporter: WorshipPdfExporter,
    private val accessService: WorshipAccessService,
    private val songAccessService: SongAccessService,
    private val songReferenceService: SongReferenceService,
    private val appointmentService: GroupAppointmentService,
    private val groupService: GroupCrudService,
    private val memberService: MemberCrudService,
    private val groupAccessService: GroupAccessService,
    private val accountService: AccountCrudService,
    private val timeProvider: TimeProvider,
    audit: AuditService,
) {

    private data class Access(val account: Account, val worship: Worship, val teams: List<WorshipTeamInfo>, val canManage: Boolean, val canEditSongs: Boolean)

    private val logger = audit.getLogger("APP Worship API")

    fun getAll(auth: Authentication, from: LocalDate?): List<WorshipEntryInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        val access = accessService.getAccess(account).associateBy { it.site.id }
        val start = from ?: timeProvider.localNow().toLocalDate()
        val groupIds = memberService.getByAccount(account).filter { it.status == MemberStatus.ACTIVE }.map { it.groupId }.toSet()
        val own = service.getByIds(appointmentService.getServiceIds(groupIds) + service.getIds(account)).filter { !it.start.toLocalDate().isBefore(start) }
        val services = (service.getFrom(access.keys, start) + own).distinctBy { it.id }.sortedWith(compareBy({ it.start }, { it.id }))
        val items = programService.count(services.map { it.id }.toSet())
        return services.map { WorshipEntryInfo.create(it, items[it.id] ?: 0, access[it.siteId]?.canManage == true) }
    }

    fun getSites(auth: Authentication): List<WorshipSiteInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        return accessService.getAccess(account).map { WorshipSiteInfo.create(it) }
    }

    fun getAccounts(auth: Authentication, siteId: Long): List<AccountInfo>? {
        val access = getManagedSite(auth, siteId) ?: return null
        return getAccountIds(access.site).mapNotNull { accountService.get(it) }.map { accountService.getInfo(it).copy(email = "") }.sortedBy { it.getTitle().lowercase() }
    }

    fun getSettings(auth: Authentication, siteId: Long): WorshipSettings? = getManagedSite(auth, siteId)?.let { settingsService.get(siteId) }

    fun updateSettings(auth: Authentication, siteId: Long, request: WorshipSettings): WorshipSettings? = getManagedSite(auth, siteId)?.let {
        logger.traceAction(auth, AuditAction.WORSHIP_SETTINGS_CHANGED, siteId.toString(), request) { settingsService.update(siteId, request) }
    }

    fun create(auth: Authentication, siteId: Long, request: WorshipChangeRequest): WorshipInfo? {
        val access = getManagedSite(auth, siteId) ?: return null
        checkAccounts(access.site, request, emptySet())
        val source = request.copyFrom?.let { service.get(it) ?: throw InvalidRequestException("Cannot find service $it") }
        val result = logger.traceCreate(auth, request) { planService.create(access.site, request, source) }
        return get(auth, result.id)
    }

    fun get(auth: Authentication, id: Long): WorshipInfo? = getAccess(auth, id)?.let { getInfo(it) }

    fun update(auth: Authentication, id: Long, request: WorshipChangeRequest): WorshipInfo? = withManaged(auth, id) { access ->
        val site = accessService.getAccess(access.account, access.worship.siteId)?.site ?: return@withManaged null
        checkAccounts(site, request, service.getPeople(access.worship).mapNotNull { it.accountId }.toSet())
        logger.traceUpdate(auth, request) { service.update(access.worship, request) }
    }

    fun cancel(auth: Authentication, id: Long): WorshipInfo? = withManaged(auth, id) { access ->
        logger.traceAction(auth, AuditAction.WORSHIP_CANCELED, id.toString()) { service.cancel(access.worship) }
    }

    fun send(auth: Authentication, id: Long): WorshipInfo? = withManaged(auth, id) { access ->
        logger.traceAction(auth, AuditAction.WORSHIP_SENT, id.toString()) { mailService.send(access.worship) }
    }

    fun export(auth: Authentication, id: Long): StreamedFile? {
        val worship = getAccess(auth, id)?.worship ?: return null
        return StreamedFile(exporter.export(planService.getPlan(worship)).inputStream(), MediaType.APPLICATION_OCTET_STREAM_TYPE).attach(exporter.getFileName(worship))
    }

    fun exportPdf(auth: Authentication, id: Long): StreamedFile? {
        val worship = getAccess(auth, id)?.worship ?: return null
        return StreamedFile(pdfExporter.export(planService.getPlan(worship)).inputStream(), MediaType.APPLICATION_OCTET_STREAM_TYPE).attach(pdfExporter.getFileName(worship))
    }

    fun addItem(auth: Authentication, id: Long, request: ProgramItemChangeRequest): WorshipInfo? = withSongs(auth, id) { access ->
        if (!access.canManage && request.songId == null) throw IllegalAccessException("You are only allowed to change songs")
        checkSong(access, request)
        logger.traceAction(auth, AuditAction.PROGRAM_ITEM_ADDED, id.toString(), request) { planService.addItem(access.worship, request) }
    }

    fun updateItem(auth: Authentication, id: Long, itemId: Long, request: ProgramItemChangeRequest): WorshipInfo? = withItem(auth, id, itemId) { access, item ->
        if (!access.canManage && request.songId == null) throw IllegalAccessException("You are only allowed to change songs")
        if (request.songId != item.songId) checkSong(access, request)
        logger.traceAction(auth, AuditAction.PROGRAM_ITEM_CHANGED, itemId.toString(), request) { planService.updateItem(access.worship, item, request) }
    }

    fun sortItems(auth: Authentication, id: Long, itemIds: List<Long>): WorshipInfo? = withSongs(auth, id) { access ->
        if (!access.canManage) {
            val points = programService.get(id).filter { it.start == null && it.songId == null }.map { it.id }
            if (itemIds.filter { it in points } != points) throw IllegalAccessException("You are only allowed to move songs")
        }
        logger.traceAction(auth, AuditAction.PROGRAM_SORTED, id.toString(), itemIds) { planService.sortItems(access.worship, itemIds) }
    }

    fun removeItem(auth: Authentication, id: Long, itemId: Long): WorshipInfo? = withItem(auth, id, itemId) { access, item ->
        logger.traceAction(auth, AuditAction.PROGRAM_ITEM_REMOVED, itemId.toString()) { planService.removeItem(access.worship, item) }
    }

    private fun checkSong(access: Access, request: ProgramItemChangeRequest) {
        if (request.songId != null && !canReadSongs(access)) throw IllegalAccessException("You are not allowed to read the songs of site ${access.worship.siteId}")
    }

    private fun canReadSongs(access: Access) = songAccessService.getAccess(access.account, access.worship.siteId) != null

    private fun checkAccounts(site: Site, request: WorshipChangeRequest, existingIds: Set<Long>) {
        val accountIds = request.people.mapNotNull { it.accountId }.toSet() - existingIds
        if (accountIds.isNotEmpty() && !getAccountIds(site).containsAll(accountIds)) throw InvalidRequestException("Only members of the teams can be selected")
    }

    private fun getAccountIds(site: Site): Set<Long> {
        return groupService.getBySite(site).map { it.group }.filter { it.type == GroupType.TEAM }
            .flatMap { memberService.get(it) }.filter { it.status == MemberStatus.ACTIVE }.map { it.accountId }.toSet()
    }

    private fun getInfo(access: Access): WorshipInfo {
        val worship = access.worship
        val plan = planService.getPlan(worship)
        val songs = plan.entries.mapNotNull { it.song }.distinctBy { it.id }
        val references = songReferenceService.get(songs)
        val songInfos = songs.associate { it.id to WorshipSongInfo.create(it, references[it.id].orEmpty()) }
        val active = worship.status == WorshipStatus.ACTIVE
        val sent = worship.sent
        return WorshipInfo(
            worship.id,
            worship.siteId,
            worship.title,
            worship.theme,
            worship.special,
            worship.offering,
            worship.start,
            plan.finish,
            plan.minutes,
            worship.status,
            sent?.utcToLocal(),
            sent != null && worship.changed.isAfter(sent),
            plan.people.map { WorshipPersonInfo(it.id, it.task, it.accountId, plan.names[it.id].orEmpty()) },
            access.teams,
            plan.entries.map { WorshipItemInfo.create(it, songInfos[it.item.songId]) },
            active && access.canManage,
            active && access.canEditSongs,
            active && access.canEditSongs && canReadSongs(access),
        )
    }

    private fun withItem(auth: Authentication, id: Long, itemId: Long, action: (Access, ProgramItem) -> Any?): WorshipInfo? = withSongs(auth, id) { access ->
        val item = planService.getItem(access.worship, itemId) ?: return@withSongs null
        if (!access.canManage && item.songId == null) throw IllegalAccessException("You are only allowed to change songs")
        action(access, item)
    }

    private fun withSongs(auth: Authentication, id: Long, action: (Access) -> Any?): WorshipInfo? {
        val access = getAccess(auth, id) ?: return null
        if (!access.canEditSongs) throw IllegalAccessException("You are not allowed to change service $id")
        action(access) ?: return null
        return get(auth, id)
    }

    private fun withManaged(auth: Authentication, id: Long, action: (Access) -> Any?): WorshipInfo? {
        val access = getAccess(auth, id) ?: return null
        if (!access.canManage) throw IllegalAccessException("You are not allowed to manage service $id")
        action(access) ?: return null
        return get(auth, id)
    }

    private fun getManagedSite(auth: Authentication, siteId: Long): WorshipAccess? {
        val account = accountService.get(auth) ?: return null
        val access = accessService.getAccess(account, siteId) ?: return null
        if (!access.canManage) throw IllegalAccessException("You are not allowed to manage the services of site $siteId")
        return access
    }

    private fun getAccess(auth: Authentication, id: Long): Access? {
        val account = accountService.get(auth) ?: return null
        val worship = service.get(id) ?: return null
        val siteAccess = accessService.getAccess(account, worship.siteId)
        val linked = appointmentService.getByService(id).mapNotNull { appointment -> groupService.get(appointment.groupId)?.let { it to appointment } }
        val isLeader = linked.any { (group, _) -> groupAccessService.canInvite(account, group) }
        val isMember = linked.any { (group, _) -> memberService.findByAccount(group, account)?.status == MemberStatus.ACTIVE }
        if (siteAccess == null && !isLeader && !isMember && id !in service.getIds(account)) return null
        val canManage = siteAccess?.canManage == true
        return Access(account, worship, linked.map { (group, appointment) -> WorshipTeamInfo(group.id, group.title, appointment.appointment.id) }, canManage, canManage || isLeader)
    }
}
