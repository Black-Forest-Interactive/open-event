package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailResult
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.worship.music.KidsMusicMailService
import de.sambalmueslie.openevent.core.module.worship.music.KidsMusicService
import de.sambalmueslie.openevent.core.module.worship.music.api.KidsMusicSettings
import de.sambalmueslie.openevent.core.module.worship.song.SongAccessService
import de.sambalmueslie.openevent.core.module.worship.song.SongReferenceService
import de.sambalmueslie.openevent.core.module.worship.song.SongService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.portal.worship.WorshipSongInfo
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
class KidsMusicGuardService(
    private val service: KidsMusicService,
    private val mailService: KidsMusicMailService,
    private val songService: SongService,
    private val songAccessService: SongAccessService,
    private val referenceService: SongReferenceService,
    private val siteService: SiteCrudService,
    private val groupService: GroupCrudService,
    private val memberService: MemberCrudService,
    private val accessService: GroupAccessService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    private val logger = audit.getLogger("APP Kids Music API")

    private data class Access(val account: Account, val site: Site, val team: Group?, val canManage: Boolean, val canSetup: Boolean)

    fun getSites(auth: Authentication): List<KidsMusicSiteInfo> {
        return service.getSiteIds().mapNotNull { getAccess(auth, it) }.map { KidsMusicSiteInfo(it.site.id, it.site.name) }.sortedBy { it.name.lowercase() }
    }

    fun get(auth: Authentication, siteId: Long): KidsMusicInfo? = getAccess(auth, siteId)?.let { getInfo(it) }

    fun updateSettings(auth: Authentication, siteId: Long, request: KidsMusicSettings): KidsMusicInfo? {
        val access = getManaged(auth, siteId) ?: return null
        val current = service.getSettings(siteId)
        if (request.groupId != current.groupId) {
            if (!access.canSetup) throw IllegalAccessException("You are not allowed to choose the team of site $siteId")
            if (request.groupId != null && getTeams(access).none { it.id == request.groupId }) throw InvalidRequestException("Cannot find team ${request.groupId}")
        }
        logger.traceAction(auth, AuditAction.KIDS_MUSIC_SETTINGS_CHANGED, siteId.toString(), request) { service.updateSettings(access.site, request) }
        return get(auth, siteId)
    }

    fun setSongs(auth: Authentication, siteId: Long, date: LocalDate, songIds: List<Long>): KidsMusicInfo? {
        val access = getManaged(auth, siteId) ?: return null
        val added = songIds - service.getSongIds(siteId)[date].orEmpty().toSet()
        if (added.isNotEmpty() && songAccessService.getAccess(access.account, siteId) == null) throw IllegalAccessException("You are not allowed to read the songs of site $siteId")
        logger.traceAction(auth, AuditAction.KIDS_MUSIC_SONGS_CHANGED, "$siteId/$date", songIds) { service.setSongs(access.site, date, songIds) }
        return getInfo(access)
    }

    fun send(auth: Authentication, siteId: Long, date: LocalDate): GroupMailResult? {
        val access = getManaged(auth, siteId) ?: return null
        return logger.traceAction(auth, AuditAction.KIDS_MUSIC_SENT, "$siteId/$date") { GroupMailResult(mailService.send(access.account, access.site, date)) }
    }

    private fun getInfo(access: Access): KidsMusicInfo {
        val siteId = access.site.id
        val songIds = service.getSongIds(siteId)
        val usage = service.getUsage(siteId)
        val songs = songService.getByIds(songIds.values.flatten().toSet() + usage.map { it.songId }).associateBy { it.id }
        val references = referenceService.get(songs.values.toList())
        val days = service.getDates(siteId).map { date ->
            val selected = songIds[date].orEmpty().mapNotNull { songs[it] }
            KidsMusicDayInfo(date, selected.map { WorshipSongInfo.create(it, references[it.id].orEmpty()) }, mailService.getText(access.site, date, selected))
        }
        return KidsMusicInfo(
            KidsMusicSiteInfo(siteId, access.site.name),
            access.team?.let { KidsMusicTeamInfo(it.id, it.title) },
            getMembers(access.team),
            mailService.getRecipients(siteId).size,
            days,
            usage.mapNotNull { value -> songs[value.songId]?.let { KidsMusicUsageInfo(it.id, it.title, value.count, value.lastSung) } },
            if (access.canManage) service.getSettings(siteId) else null,
            if (access.canSetup) getTeams(access) else emptyList(),
            access.canManage,
            access.canManage && songAccessService.getAccess(access.account, siteId) != null,
        )
    }

    private fun getMembers(team: Group?): List<KidsMusicMemberInfo> {
        val members = team?.let { memberService.get(it) }.orEmpty().filter { it.status == MemberStatus.ACTIVE }
        val responsibilities = memberService.getResponsibilities(members)
        return members.sortedBy { it.role }.mapNotNull { member ->
            accountService.get(member.accountId)?.let { KidsMusicMemberInfo(accountService.getInfo(it).copy(email = ""), member.role, responsibilities[member.id].orEmpty()) }
        }
    }

    private fun getTeams(access: Access): List<KidsMusicTeamInfo> {
        val manager = accessService.isManager(access.account, access.site.id)
        return groupService.getBySite(access.site).map { it.group }
            .filter { service.isTeam(it, access.site.id) && (manager || it.id == access.team?.id || accessService.canInvite(access.account, it)) }
            .map { KidsMusicTeamInfo(it.id, it.title) }.sortedBy { it.title.lowercase() }
    }

    private fun getManaged(auth: Authentication, siteId: Long): Access? {
        val access = getAccess(auth, siteId) ?: return null
        if (!access.canManage) throw IllegalAccessException("You are not allowed to manage the music of site $siteId")
        return access
    }

    private fun getAccess(auth: Authentication, siteId: Long): Access? {
        val account = accountService.get(auth) ?: return null
        val site = siteService.get(siteId)?.takeIf { it.status == SiteStatus.ACTIVE } ?: return null
        val kidsGroups = service.getKidsGroups(siteId)
        if (kidsGroups.isEmpty()) return null
        val team = service.getTeam(siteId)
        val canSetup = accessService.isManager(account, siteId) || kidsGroups.any { accessService.canInvite(account, it) }
        val canManage = canSetup || team != null && accessService.canInvite(account, team)
        val readable = canManage || (kidsGroups + listOfNotNull(team)).any { memberService.findByAccount(it, account)?.status == MemberStatus.ACTIVE }
        return if (readable) Access(account, site, team, canManage, canSetup) else null
    }
}
