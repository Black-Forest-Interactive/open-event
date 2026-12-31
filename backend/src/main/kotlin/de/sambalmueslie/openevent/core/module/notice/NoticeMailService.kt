package de.sambalmueslie.openevent.core.module.notice

import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import jakarta.inject.Singleton

@Singleton
class NoticeMailService(
    private val accountService: AccountCrudService,
    private val mailSender: MailSender,
) {

    companion object {
        private const val MAX_MESSAGE_LENGTH = 2000
        private val LINE_BREAKS = Regex("[\\r\\n]+")
    }

    fun send(actor: Account, notice: Notice, message: String) {
        val text = message.trim()
        if (text.isEmpty()) throw InvalidRequestException("Message cannot be blank")
        if (text.length > MAX_MESSAGE_LENGTH) throw InvalidRequestException("Message is too long")
        if (notice.accountId == actor.id) throw InvalidRequestException("You cannot answer your own notice")
        val sender = accountService.getInfo(actor)
        if (sender.email.isBlank()) throw InvalidRequestException("Sender has no email address")
        val recipient = accountService.get(notice.accountId)?.let { accountService.getInfo(it) }?.takeIf { it.email.isNotBlank() } ?: throw InvalidRequestException("Author cannot be reached")
        val name = sender.getTitle()
        val subject = "Nachricht zu deinem Inserat „${notice.title}“".replace(LINE_BREAKS, " ")
        val footer = "$name hat diese Nachricht zu deinem Inserat „${notice.title}“ am Schwarzen Brett geschickt. Antworten gehen direkt an $name."
        val mail = Mail(subject, null, "$text\n\n-- \n$footer", replyTo = MailParticipant(name, sender.email))
        mailSender.send(mail, listOf(MailParticipant(recipient.getTitle(), recipient.email)), single = true)
    }

}
