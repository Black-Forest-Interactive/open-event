package de.sambalmueslie.openevent.infrastructure.mail.db

import de.sambalmueslie.openevent.infrastructure.mail.api.Attachment
import jakarta.persistence.*
import java.time.LocalDateTime

@Suppress("JpaObjectClassSignatureInspection")
@Entity(name = "MailAttachment")
@Table(name = "mail_attachment")
class MailAttachmentData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long,
    @Column var name: String,
    @Column var mimeType: String,
    @Column var data: ByteArray,
    @Column var created: LocalDateTime,
) {
    fun convert() = Attachment(name, data, mimeType, id)
}
