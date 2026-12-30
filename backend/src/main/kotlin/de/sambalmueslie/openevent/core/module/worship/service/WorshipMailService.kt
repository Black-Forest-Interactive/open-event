package de.sambalmueslie.openevent.core.module.worship.service

import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPlan
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipRecipient
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipSettings
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.forEachWithTryCatch
import de.sambalmueslie.openevent.infrastructure.mail.api.Attachment
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import de.sambalmueslie.openevent.infrastructure.time.utcToLocal
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton
import java.time.format.DateTimeFormatter
import java.util.Locale

@Singleton
class WorshipMailService(
    private val service: WorshipService,
    private val planService: WorshipPlanService,
    private val settingsService: WorshipSettingsService,
    private val exporter: WorshipExcelExporter,
    private val siteService: SiteCrudService,
    private val moduleService: ModuleService,
    private val mailSender: MailSender,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private val DAY = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMAN)
        private val TIME = DateTimeFormatter.ofPattern("H:mm", Locale.GERMAN)
        private val CONTROL = Regex("\\p{Cntrl}+")
    }

    @Scheduled(cron = "0 10/15 * * * ?")
    fun process() {
        if (moduleService.isEnabled(WorshipModule.KEY) && moduleService.isEnabled(SiteModule.KEY)) sendDue()
    }

    fun sendDue() {
        val now = timeProvider.localNow()
        service.getUnsent(now, now.plusDays(WorshipSettingsService.MAX_DAYS + 1L)).groupBy { it.siteId }.entries.forEachWithTryCatch { (siteId, services) ->
            if (siteService.get(siteId)?.status != SiteStatus.ACTIVE) return@forEachWithTryCatch
            val settings = settingsService.get(siteId)
            if (settings.recipients.isEmpty()) return@forEachWithTryCatch
            services.filter { isDue(it, settings) }.forEachWithTryCatch { worship ->
                val plan = planService.getPlan(worship)
                if (plan.entries.any { it.item.start == null } && service.markFirstSent(worship)) send(plan, settings.recipients)
            }
        }
    }

    fun send(worship: Worship) {
        service.checkActive(worship)
        val recipients = settingsService.get(worship.siteId).recipients
        if (recipients.isEmpty()) throw InvalidRequestException("There are no recipients")
        send(planService.getPlan(worship), recipients)
        service.markSent(worship)
    }

    private fun isDue(worship: Worship, settings: WorshipSettings): Boolean {
        val due = worship.start.toLocalDate().minusDays(settings.sendDays?.toLong() ?: return false).atTime(settings.sendTime)
        return !timeProvider.localNow().isBefore(due) && worship.created.utcToLocal().isBefore(due)
    }

    private fun send(plan: WorshipPlan, recipients: List<WorshipRecipient>) {
        val worship = plan.worship
        val prefix = if (worship.sent == null) "" else "Aktualisiert: "
        val subject = "${prefix}Minutenprogramm ${worship.title} am ${worship.start.format(DAY)}".replace(CONTROL, " ")
        val attachment = Attachment(exporter.getFileName(worship), exporter.export(plan), WorshipExcelExporter.MIME_TYPE)
        mailSender.send(Mail(subject, null, createText(plan), attachments = mutableListOf(attachment)), recipients.map { MailParticipant(it.name.ifEmpty { it.email }, it.email) }, single = true)
    }

    private fun createText(plan: WorshipPlan): String {
        val worship = plan.worship
        val facts = listOf("Thema" to worship.theme, "Besonderes" to worship.special, "Opfer" to worship.offering) + plan.people.map { it.task to plan.names[it.id].orEmpty() }
        val lines = facts.filter { it.second.isNotEmpty() }.joinToString("\n") { "${it.first}: ${it.second}" }
        val intro = "Hallo zusammen,\n\nim Anhang ist das Minutenprogramm für „${worship.title}“ am ${worship.start.format(DAY)} um ${worship.start.format(TIME)} Uhr."
        return listOf(intro, lines).filter { it.isNotEmpty() }.joinToString("\n\n")
    }
}
