package de.sambalmueslie.openevent.infrastructure.mail.external

import de.sambalmueslie.openevent.api.SettingsAPI
import de.sambalmueslie.openevent.config.MailConfig
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.context.annotation.Requirements
import io.micronaut.context.annotation.Requires
import io.micronaut.context.env.Environment
import jakarta.inject.Singleton
import jakarta.mail.Message
import org.simplejavamail.MailException
import org.simplejavamail.api.email.Email
import org.simplejavamail.api.email.Recipient
import org.simplejavamail.api.mailer.Mailer
import org.simplejavamail.email.EmailBuilder
import org.simplejavamail.mailer.MailerBuilder
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
@Requirements(
    Requires(notEnv = [Environment.TEST]),
    Requires(property = "mail.enabled", value = "true"),
)
class SimpleJavaMailClient(
    private val config: MailConfig,
    private val settingsService: SettingsService
) : MailClient {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(SimpleJavaMailClient::class.java)
        private const val RECONNECTION_DELAY = 10000L
    }

    private var mailer = createMailer()

    private fun createMailer(): Mailer = MailerBuilder
        .withSMTPServer(config.server, config.port, config.username, config.password)
        .withTransportStrategy(config.transportStrategy)
        .withDebugLogging(false)
        .buildMailer()

    override fun send(
        mail: Mail,
        from: MailParticipant,
        to: List<MailParticipant>,
        bcc: List<MailParticipant>
    ): Boolean {
        logger.debug("Send mail '${mail.subject}' to ${to.joinToString { it.address }}")
        val builder = EmailBuilder.startingBlank()
        to.forEach { builder.withRecipients(Recipient(it.name, it.address, Message.RecipientType.TO, null)) }
        bcc.forEach { builder.withRecipients(Recipient(it.name, it.address, Message.RecipientType.BCC, null)) }
        val replyTo = mail.replyTo
        if (replyTo == null) builder.withReplyTo(getReplyToAddress()) else builder.withReplyTo(replyTo.name, replyTo.address)

        builder.withSubject(mail.subject)
        builder.from(from.name, from.address)
        mail.plainText?.let { builder.withPlainText(it) }
        mail.htmlText?.let { builder.withHTMLText(it) }
        mail.attachments.forEach { builder.withAttachment(it.name, it.data, it.mimeType) }

        val email = builder.buildEmail()
        return sendMail(email)
    }

    private fun getReplyToAddress(): String {
        val settings = settingsService.findByKey(SettingsAPI.SETTINGS_MAIL_REPLY_TO_ADDRESS)

        val value = settings?.value as? String
        if (value.isNullOrBlank()) return config.replyToAddress

        return value
    }

    private fun sendMail(email: Email): Boolean {
        return try {
            mailer.sendMail(email)
            true
        } catch (e: MailException) {
            logger.error("Failed to send mail '${email.subject}' to ${email.recipients}", e)
            mailer.shutdownConnectionPool()
            mailer = createMailer()
            Thread.sleep(RECONNECTION_DELAY)
            false
        }
    }
}
