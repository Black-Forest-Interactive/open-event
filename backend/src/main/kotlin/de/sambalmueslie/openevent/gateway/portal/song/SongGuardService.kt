package de.sambalmueslie.openevent.gateway.portal.song

import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.music.KidsMusicService
import de.sambalmueslie.openevent.core.module.worship.song.SongAccessService
import de.sambalmueslie.openevent.core.module.worship.song.SongFolderService
import de.sambalmueslie.openevent.core.module.worship.song.SongReferenceService
import de.sambalmueslie.openevent.core.module.worship.song.SongService
import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.core.module.worship.song.api.SongAccess
import de.sambalmueslie.openevent.core.module.worship.song.api.SongChangeRequest
import de.sambalmueslie.openevent.core.module.worship.song.program.ProgramService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
class SongGuardService(
    private val service: SongService,
    private val accessService: SongAccessService,
    private val songReferenceService: SongReferenceService,
    private val folderService: SongFolderService,
    private val musicService: KidsMusicService,
    private val programService: ProgramService,
    private val referenceService: ReferenceCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    private val logger = audit.getLogger("APP Song API")

    fun getAll(auth: Authentication): List<SongInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        val access = accessService.getAccess(account).associateBy { it.site.id }
        val songs = service.getAll(access.values.map { it.site })
        val references = songReferenceService.get(songs)
        val lastSung = programService.getLastSung(songs)
        return songs.map { SongInfo.create(it, references[it.id].orEmpty(), lastSung[it.id], access.getValue(it.siteId).canManage) }
    }

    fun getSites(auth: Authentication): List<SongSiteInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        return accessService.getAccess(account).map { SongSiteInfo.create(it, folderService.get(it.site)) }
    }

    fun getUsage(auth: Authentication, from: LocalDate): List<SongUsageInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        val songs = service.getAll(accessService.getAccess(account).map { it.site })
        return programService.getUsage(songs, from).map { (songId, count) -> SongUsageInfo(songId, count) }
    }

    fun get(auth: Authentication, id: Long): SongInfo? {
        val account = accountService.get(auth) ?: return null
        val song = service.get(id) ?: return null
        val access = accessService.getAccess(account, song.siteId) ?: return null
        return getInfo(song, access.canManage)
    }

    fun create(auth: Authentication, siteId: Long, request: SongChangeRequest): SongInfo? {
        val account = accountService.get(auth) ?: return null
        val access = accessService.getAccess(account, siteId) ?: return null
        checkManage(access)
        return getInfo(logger.traceCreate(auth, request) { service.create(access.site, request) }, true)
    }

    fun update(auth: Authentication, id: Long, request: SongChangeRequest): SongInfo? =
        withManaged(auth, id) { _, song -> getInfo(logger.traceUpdate(auth, request) { service.update(song, request) }, true) }

    fun delete(auth: Authentication, id: Long): Song? =
        withManaged(auth, id) { account, song ->
            if (musicService.isUsed(song)) throw InvalidRequestException("Song ${song.id} is planned for the kids")
            logger.traceDelete(auth) { service.delete(account, song) }
        }

    fun addReference(auth: Authentication, id: Long, request: ReferenceChangeRequest): Reference? =
        withManaged(auth, id) { account, song ->
            logger.traceAction(auth, AuditAction.SONG_REFERENCE_ADDED, id.toString(), request) { songReferenceService.create(account, song, request) }
        }

    fun sortReferences(auth: Authentication, id: Long, referenceIds: List<Long>): List<Reference>? =
        withManaged(auth, id) { _, song ->
            logger.traceAction(auth, AuditAction.SONG_REFERENCE_CHANGED, id.toString(), referenceIds) { songReferenceService.sort(song, referenceIds) }
        }

    fun updateReference(auth: Authentication, id: Long, referenceId: Long, request: ReferenceChangeRequest): Reference? =
        withManaged(auth, id) { account, song ->
            val reference = songReferenceService.get(song, referenceId) ?: return@withManaged null
            logger.traceAction(auth, AuditAction.SONG_REFERENCE_CHANGED, id.toString(), request) { referenceService.update(account, reference.id, request) }
        }

    fun removeReference(auth: Authentication, id: Long, referenceId: Long): Reference? =
        withManaged(auth, id) { account, song ->
            val reference = songReferenceService.get(song, referenceId) ?: return@withManaged null
            logger.traceAction(auth, AuditAction.SONG_REFERENCE_REMOVED, id.toString(), referenceId) { referenceService.delete(account, reference.id) }
        }

    fun addFolder(auth: Authentication, siteId: Long, request: ReferenceChangeRequest): Reference? =
        withSite(auth, siteId) { account, site ->
            logger.traceAction(auth, AuditAction.SONG_FOLDER_ADDED, siteId.toString(), request) { folderService.create(account, site, request) }
        }

    fun sortFolders(auth: Authentication, siteId: Long, referenceIds: List<Long>): List<Reference>? =
        withSite(auth, siteId) { _, site ->
            logger.traceAction(auth, AuditAction.SONG_FOLDER_CHANGED, siteId.toString(), referenceIds) { folderService.sort(site, referenceIds) }
        }

    fun updateFolder(auth: Authentication, siteId: Long, referenceId: Long, request: ReferenceChangeRequest): Reference? =
        withSite(auth, siteId) { account, site ->
            val folder = folderService.get(site, referenceId) ?: return@withSite null
            logger.traceAction(auth, AuditAction.SONG_FOLDER_CHANGED, siteId.toString(), request) { referenceService.update(account, folder.id, request) }
        }

    fun removeFolder(auth: Authentication, siteId: Long, referenceId: Long): Reference? =
        withSite(auth, siteId) { account, site ->
            val folder = folderService.get(site, referenceId) ?: return@withSite null
            logger.traceAction(auth, AuditAction.SONG_FOLDER_REMOVED, siteId.toString(), referenceId) { referenceService.delete(account, folder.id) }
        }

    private fun <T> withSite(auth: Authentication, siteId: Long, action: (Account, Site) -> T?): T? {
        val account = accountService.get(auth) ?: return null
        val access = accessService.getAccess(account, siteId) ?: return null
        checkManage(access)
        return action(account, access.site)
    }

    private fun getInfo(song: Song, canManage: Boolean) = SongInfo.create(song, songReferenceService.get(song), programService.getLastSung(listOf(song))[song.id], canManage)

    private fun <T> withManaged(auth: Authentication, id: Long, action: (Account, Song) -> T?): T? {
        val account = accountService.get(auth) ?: return null
        val song = service.get(id) ?: return null
        checkManage(accessService.getAccess(account, song.siteId) ?: return null)
        return action(account, song)
    }

    private fun checkManage(access: SongAccess) {
        if (!access.canManage) throw IllegalAccessException("You are not allowed to manage the songs of site ${access.site.id}")
    }
}
