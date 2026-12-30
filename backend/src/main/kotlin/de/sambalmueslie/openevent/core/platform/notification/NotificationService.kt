package de.sambalmueslie.openevent.core.platform.notification


import de.sambalmueslie.openevent.api.SettingsAPI
import de.sambalmueslie.openevent.common.PageSequence
import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.ProfileCrudService
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.core.platform.account.api.Profile
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationScheme
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationType
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.*

@Singleton
class NotificationService(
    private val profileService: ProfileCrudService,
    private val typeService: NotificationTypeCrudService,
    private val templateService: NotificationTemplateCrudService,
    private val schemeService: NotificationSchemeCrudService,
    private val settingsService: SettingsService,
    private val renderer: TemplateRenderer,
    private val sender: MailSender,
    private val moduleService: ModuleService,
    private val accountStorage: AccountStorage,
) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(NotificationService::class.java)
    }

    fun <T> process(event: NotificationEvent<T>, additionalRecipients: Collection<AccountInfo>) {
        val (type, mail) = prepare(event) ?: return

        notify(event, mail, additionalRecipients)

        val schemes = PageableSequence { schemeService.getByType(type, it) }
        schemes.forEach { processScheme(event, mail, it) }
    }

    fun <T> processPersonal(event: NotificationEvent<T>, recipient: AccountInfo): Boolean {
        if (recipient.email.isBlank()) {
            logger.warn("[${event.key}] skipping recipient without email: ${recipient.id}")
            return false
        }
        if (isDisabled(recipient)) return false
        val (_, mail) = prepare(event) ?: return false
        sender.send(mail, listOf(recipient.toParticipant()), emptyList(), single = true)
        return true
    }

    private fun isDisabled(recipient: AccountInfo) = recipient.id > 0 && accountStorage.get(recipient.id)?.status == AccountStatus.DISABLED

    private fun <T> prepare(event: NotificationEvent<T>): Pair<NotificationType, Mail>? {
        val key = event.key
        if (!moduleService.isNotificationEnabled(key)) {
            logger.info("[$key] module is disabled - skipping")
            return null
        }
        val type = typeService.findByKey(key)
        if (type == null) {
            logger.warn("Cannot find definition by $key")
            return null
        }
        logger.debug("[$key] found type ${type.id} / ${type.key}")
        if (!type.enabled) {
            logger.info("[$key] notification type is disabled - skipping")
            return null
        }
        val template = templateService.find(type, Locale.GERMAN)
        if (template == null) {
            logger.warn("Cannot find template for type ${type.key}")
            return null
        }
        logger.debug("[$key] found template ${template.id}")
        val mail = renderer.render(event, template)
        event.attachments.forEach { mail.attachments.add(it) }
        return Pair(type, mail)
    }

    private fun <T> processScheme(event: NotificationEvent<T>, mail: Mail, scheme: NotificationScheme) {
        val subscriber = PageSequence { schemeService.getSubscriber(scheme, it) }
        subscriber.forEach { notify(event, mail, it.content) }
    }


    private fun <T> notify(event: NotificationEvent<T>, mail: Mail, recipients: Collection<AccountInfo>) {
        if (recipients.isEmpty()) return logger.debug("[${event.key}] no recipients found - aborting")
        val (withEmail, withoutEmail) = recipients.filterNot { isDisabled(it) }.partition { it.email.isNotBlank() }
        if (withoutEmail.isNotEmpty()) {
            logger.warn("[${event.key}] skipping recipients without email: ${withoutEmail.map { it.id }}")
        }
        if (withEmail.isEmpty()) return logger.debug("[${event.key}] no recipients with email found - aborting")
        val to = withEmail.map { it.toParticipant() }
        val adminEmail = settingsService.findByKey(SettingsAPI.SETTINGS_MAIL_DEFAULT_ADMIN_ADDRESS)?.value as? String
        val bcc = if (adminEmail != null) listOf(MailParticipant("", adminEmail)) else emptyList()
        if (event.useActorAsSender) {
            val actorProfile = profileService.getForAccount(event.actor)
            if (actorProfile != null) {
                sender.send(mail, actorProfile.toParticipant(), to, bcc, single = true)
            } else {
                sender.send(mail, to, bcc, single = true)
            }
        } else {
            sender.send(mail, to, bcc, single = true)
        }
    }

}

private fun AccountInfo.toParticipant(): MailParticipant {
    return MailParticipant(getTitle(), email)
}

private fun Profile.toParticipant(): MailParticipant {
    return MailParticipant(getTitle(), email ?: "")
}
