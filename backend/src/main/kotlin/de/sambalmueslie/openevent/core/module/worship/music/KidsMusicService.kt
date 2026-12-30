package de.sambalmueslie.openevent.core.module.worship.music

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.kids.KidsDayService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsGroupService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDay
import de.sambalmueslie.openevent.core.module.worship.music.api.KidsMusicSettings
import de.sambalmueslie.openevent.core.module.worship.music.api.KidsMusicUsage
import de.sambalmueslie.openevent.core.module.worship.music.db.KidsMusicData
import de.sambalmueslie.openevent.core.module.worship.music.db.KidsMusicRepository
import de.sambalmueslie.openevent.core.module.worship.music.db.KidsSongRelation
import de.sambalmueslie.openevent.core.module.worship.music.db.KidsSongRelationRepository
import de.sambalmueslie.openevent.core.module.worship.song.SongService
import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

@Singleton
open class KidsMusicService(
    private val repository: KidsMusicRepository,
    private val songRepository: KidsSongRelationRepository,
    private val songService: SongService,
    private val kidsGroupService: KidsGroupService,
    private val dayService: KidsDayService,
    private val groupService: GroupCrudService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        const val MAX_DAYS = 14
        private const val MAX_SONGS = 20
        private const val PLANNED_WEEKS = 8L
        private const val DEFAULT_SUNDAYS = 4
        private const val USAGE_MONTHS = 6L
        private val DEFAULT_TIME = LocalTime.of(18, 0)
    }

    fun getSiteIds(): Set<Long> {
        return getKidsGroups().mapNotNull { groupService.getSite(it)?.siteId }.toSet()
    }

    fun getKidsGroups(siteId: Long): List<Group> {
        return getKidsGroups().filter { groupService.getSite(it)?.siteId == siteId }
    }

    private fun getKidsGroups(): List<Group> {
        return groupService.getByIds(kidsGroupService.getAll().map { it.groupId }.toSet()).filter { it.status == GroupStatus.ACTIVE && kidsGroupService.get(it) != null }
    }

    fun getSettings(siteId: Long): KidsMusicSettings {
        return repository.findBySiteId(siteId)?.convert() ?: KidsMusicSettings(null, null, DEFAULT_TIME)
    }

    fun getAutomatic(): Set<Long> {
        return repository.findBySendDaysIsNotNull().map { it.siteId }.toSet()
    }

    fun getSiteIds(groupIds: Set<Long>): Set<Long> {
        if (groupIds.isEmpty()) return emptySet()
        return repository.findByGroupIdIn(groupIds).map { it.siteId }.toSet()
    }

    fun getTeam(siteId: Long): Group? {
        val group = getSettings(siteId).groupId?.let { groupService.get(it) } ?: return null
        return group.takeIf { isTeam(it, siteId) }
    }

    fun isTeam(group: Group, siteId: Long): Boolean {
        return group.type == GroupType.TEAM && group.status == GroupStatus.ACTIVE && groupService.getSite(group)?.siteId == siteId
    }

    @Transactional
    open fun updateSettings(site: Site, request: KidsMusicSettings): KidsMusicSettings {
        if (request.sendDays != null && request.sendDays !in 0..MAX_DAYS) throw InvalidRequestException("Days are not valid")
        if (request.groupId != null && groupService.get(request.groupId)?.let { isTeam(it, site.id) } != true) throw InvalidRequestException("Cannot find team ${request.groupId}")
        val existing = repository.findBySiteId(site.id)
        val processed = listOfNotNull(existing?.processed, getDue(site.id, request).lastOrNull()).maxOrNull()
        val data = KidsMusicData(site.id, request.groupId, request.sendDays, request.sendTime, processed)
        return (if (existing == null) repository.save(data) else repository.update(data)).convert()
    }

    fun getDates(siteId: Long): List<LocalDate> {
        val today = timeProvider.localNow().toLocalDate()
        val planned = getDays(siteId, today, today.plusWeeks(PLANNED_WEEKS))
        val canceled = getCanceled(planned)
        val sunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val dates = planned.map { it.date }.toSet().ifEmpty { (0L until DEFAULT_SUNDAYS).map { sunday.plusWeeks(it) }.toSet() }
        return (dates + getSongIds(siteId).keys - canceled).sorted()
    }

    fun getSongIds(siteId: Long): Map<LocalDate, List<Long>> {
        return songRepository.findBySiteIdAndDateGreaterThanEqualsOrderByPosition(siteId, timeProvider.localNow().toLocalDate()).groupBy({ it.date }, { it.songId })
    }

    fun getSongs(siteId: Long, date: LocalDate): List<Song> {
        val songIds = getSongIds(siteId)[date].orEmpty()
        val songs = songService.getByIds(songIds.toSet()).associateBy { it.id }
        return songIds.mapNotNull { songs[it] }
    }

    @Transactional
    open fun setSongs(site: Site, date: LocalDate, songIds: List<Long>): List<Long> {
        if (date !in getDates(site.id)) throw InvalidRequestException("There is nothing planned on $date")
        if (songIds.size > MAX_SONGS) throw InvalidRequestException("Too many songs")
        if (songIds.toSet().size != songIds.size) throw InvalidRequestException("Songs must be different")
        if (songService.getByIds(songIds.toSet()).count { it.siteId == site.id } != songIds.size) throw InvalidRequestException("Cannot find all songs")
        songRepository.deleteBySiteIdAndDate(site.id, date)
        songIds.forEachIndexed { index, songId -> songRepository.save(KidsSongRelation(site.id, date, songId, index)) }
        return songIds
    }

    fun isUsed(song: Song): Boolean {
        return songRepository.existsBySongId(song.id)
    }

    fun getUsage(siteId: Long): List<KidsMusicUsage> {
        val today = timeProvider.localNow().toLocalDate()
        val songs = songRepository.findBySiteIdAndDateLessThanEquals(siteId, today)
        if (songs.isEmpty()) return emptyList()
        val canceled = getCanceled(getDays(siteId, songs.minOf { it.date }, today))
        val from = today.minusMonths(USAGE_MONTHS)
        return songs.filter { it.date !in canceled }.groupBy({ it.songId }, { it.date })
            .map { (songId, dates) -> KidsMusicUsage(songId, dates.count { !it.isBefore(from) }, dates.max()) }
    }

    @Transactional
    open fun takeDue(siteId: Long): List<LocalDate> {
        val processed = repository.findBySiteId(siteId)?.processed
        val due = getDue(siteId, getSettings(siteId)).filter { processed == null || it > processed }
        val last = due.lastOrNull() ?: return emptyList()
        return if (repository.markProcessed(siteId, last) > 0) due else emptyList()
    }

    private fun getDue(siteId: Long, settings: KidsMusicSettings): List<LocalDate> {
        val days = settings.sendDays?.toLong() ?: return emptyList()
        val now = timeProvider.localNow()
        return getDates(siteId).filter { !now.isBefore(it.minusDays(days).atTime(settings.sendTime)) }
    }

    private fun getDays(siteId: Long, from: LocalDate, until: LocalDate): List<KidsDay> {
        val groupIds = getKidsGroups(siteId).map { it.id }.toSet()
        return dayService.getBetween(from, until).filter { it.groupId in groupIds }
    }

    private fun getCanceled(days: List<KidsDay>): Set<LocalDate> {
        return days.groupBy { it.date }.filterValues { group -> group.all { it.canceled } }.keys
    }
}
