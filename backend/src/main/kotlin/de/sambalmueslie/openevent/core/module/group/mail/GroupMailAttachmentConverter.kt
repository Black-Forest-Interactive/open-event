package de.sambalmueslie.openevent.core.module.group.mail

import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailAttachment
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.mail.api.Attachment
import jakarta.inject.Singleton
import java.util.Base64

@Singleton
class GroupMailAttachmentConverter {

    companion object {
        const val MAX_AMOUNT = 5
        const val MAX_TOTAL_SIZE = 5 * 1024 * 1024
        private const val MAX_NAME_LENGTH = 200
        private val INVALID_CHARACTERS = Regex("[\\p{Cntrl}\\p{Cf}\"<>:|?*]")
        private val MIME_TYPES = mapOf(
            "pdf" to "application/pdf",
            "txt" to "text/plain",
            "csv" to "text/csv",
            "jpg" to "image/jpeg",
            "jpeg" to "image/jpeg",
            "png" to "image/png",
            "gif" to "image/gif",
            "webp" to "image/webp",
            "heic" to "image/heic",
            "doc" to "application/msword",
            "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "xls" to "application/vnd.ms-excel",
            "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "ppt" to "application/vnd.ms-powerpoint",
            "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "odt" to "application/vnd.oasis.opendocument.text",
            "ods" to "application/vnd.oasis.opendocument.spreadsheet",
            "odp" to "application/vnd.oasis.opendocument.presentation",
        )
    }

    fun convert(attachments: List<GroupMailAttachment>): MutableList<Attachment> {
        if (attachments.size > MAX_AMOUNT) throw InvalidRequestException("Only $MAX_AMOUNT attachments are allowed")
        if (attachments.sumOf { it.data.length.toLong() } / 4 * 3 > MAX_TOTAL_SIZE + 3L * MAX_AMOUNT) throw InvalidRequestException("Attachments are too large")
        val result = attachments.map { convert(it) }.toMutableList()
        if (result.sumOf { it.data.size } > MAX_TOTAL_SIZE) throw InvalidRequestException("Attachments are too large")
        return result
    }

    private fun convert(attachment: GroupMailAttachment): Attachment {
        val name = attachment.name.substringAfterLast('/').substringAfterLast('\\').replace(INVALID_CHARACTERS, "").trim()
        val extension = name.substringAfterLast('.', "").lowercase()
        val mimeType = MIME_TYPES[extension] ?: throw InvalidRequestException("File type is not allowed")
        if (name.length > MAX_NAME_LENGTH || name.substringBeforeLast('.').isBlank()) throw InvalidRequestException("File name is not valid")
        val data = decode(attachment.data)
        if (data.isEmpty()) throw InvalidRequestException("File is empty")
        return Attachment(name, data, mimeType)
    }

    private fun decode(data: String): ByteArray {
        return try {
            Base64.getDecoder().decode(data)
        } catch (e: IllegalArgumentException) {
            throw InvalidRequestException("File cannot be read")
        }
    }
}
