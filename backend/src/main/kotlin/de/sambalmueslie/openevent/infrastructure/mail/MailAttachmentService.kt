package de.sambalmueslie.openevent.infrastructure.mail

import de.sambalmueslie.openevent.common.findByIdOrNull
import de.sambalmueslie.openevent.infrastructure.mail.api.Attachment
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.db.MailAttachmentData
import de.sambalmueslie.openevent.infrastructure.mail.db.MailAttachmentRepository
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class MailAttachmentService(
    private val repository: MailAttachmentRepository,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(MailAttachmentService::class.java)
        private const val RETENTION_DAYS = 30L
    }

    fun store(mail: Mail): Mail {
        if (mail.attachments.isEmpty()) return mail
        return mail.copy(attachments = mail.attachments.map { store(it) }.toMutableList())
    }

    private fun store(attachment: Attachment): Attachment {
        val data = repository.save(MailAttachmentData(0, attachment.name, attachment.mimeType, attachment.data, timeProvider.now()))
        return Attachment(attachment.name, ByteArray(0), attachment.mimeType, data.id)
    }

    fun load(mail: Mail): Mail? {
        if (mail.attachments.none { it.id != null }) return mail
        val attachments = mail.attachments.map { attachment ->
            if (attachment.id == null) attachment else repository.findByIdOrNull(attachment.id)?.convert() ?: return null
        }
        return mail.copy(attachments = attachments.toMutableList())
    }

    @Scheduled(cron = "0 30 3 * * ?")
    fun cleanup() {
        val deleted = repository.deleteByCreatedLessThan(timeProvider.now().minusDays(RETENTION_DAYS))
        if (deleted > 0) logger.info("Deleted $deleted mail attachments")
    }
}
