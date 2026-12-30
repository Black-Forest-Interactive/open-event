package de.sambalmueslie.openevent.core.module.worship.music

import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.song.SongFolderService
import de.sambalmueslie.openevent.core.module.worship.song.SongReferenceService
import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.forEachWithTryCatch
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*

@Singleton
class KidsMusicMailService(
    private val service: KidsMusicService,
    private val referenceService: SongReferenceService,
    private val folderService: SongFolderService,
    private val memberService: MemberCrudService,
    private val accountService: AccountCrudService,
    private val siteService: SiteCrudService,
    private val moduleService: ModuleService,
    private val mailSender: MailSender,
) {

    companion object {
        private val DAY = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMAN)
        private val MODULES = listOf(WorshipModule.KEY, SiteModule.KEY, GroupModule.KEY)
    }

    @Scheduled(cron = "0 5/15 * * * ?")
    fun process() {
        if (MODULES.all { moduleService.isEnabled(it) }) sendDue()
    }

    fun sendDue() {
        service.getAutomatic().forEachWithTryCatch { siteId ->
            val site = siteService.get(siteId)?.takeIf { it.status == SiteStatus.ACTIVE } ?: return@forEachWithTryCatch
            service.takeDue(siteId).forEachWithTryCatch { date ->
                val recipients = getRecipients(siteId)
                val songs = service.getSongs(siteId, date)
                if (songs.isNotEmpty() && recipients.isNotEmpty()) send(date, createText(site, date, songs), recipients, null)
            }
        }
    }

    fun send(actor: Account, site: Site, date: LocalDate): Int {
        val songs = service.getSongs(site.id, date)
        if (songs.isEmpty()) throw InvalidRequestException("There are no songs on $date")
        val recipients = getRecipients(site.id)
        if (recipients.isEmpty()) throw InvalidRequestException("Nobody can be reached")
        val sender = accountService.getInfo(actor)
        send(date, createText(site, date, songs), recipients, sender.email.ifBlank { null }?.let { MailParticipant(sender.getTitle(), it) })
        return recipients.size
    }

    fun getText(site: Site, date: LocalDate, songs: List<Song>): String {
        return if (songs.isEmpty()) "" else createText(site, date, songs)
    }

    fun getRecipients(siteId: Long): List<MailParticipant> {
        val team = service.getTeam(siteId) ?: return emptyList()
        return memberService.get(team).filter { it.status == MemberStatus.ACTIVE }
            .mapNotNull { accountService.get(it.accountId) }
            .map { accountService.getInfo(it) }
            .filter { it.email.isNotBlank() }
            .map { MailParticipant(it.getTitle(), it.email) }
    }

    private fun send(date: LocalDate, text: String, recipients: List<MailParticipant>, replyTo: MailParticipant?) {
        mailSender.send(Mail("Lieder für den Kindergottesdienst am ${date.format(DAY)}", null, "Hallo zusammen,\n\n$text", replyTo = replyTo), recipients, single = true)
    }

    private fun createText(site: Site, date: LocalDate, songs: List<Song>): String {
        val references = referenceService.get(songs)
        val lines = songs.flatMapIndexed { index, song ->
            val key = song.key?.let { " ($it)" }.orEmpty()
            listOf("${index + 1}. ${song.title}$key") + references[song.id].orEmpty().map { "   ${it.title}: ${it.url}" }
        }
        val folders = folderService.get(site).map { "${it.title}: ${it.url}" }
        val blocks = listOf("Lieder für den Kindergottesdienst am ${date.format(DAY)}:", lines.joinToString("\n"), folders.joinToString("\n"))
        return blocks.filter { it.isNotEmpty() }.joinToString("\n\n")
    }
}
