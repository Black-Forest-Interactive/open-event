package de.sambalmueslie.openevent.core.module.group.mail.api

data class GroupMailRequest(
    val target: GroupMailTarget,
    val appointmentId: Long?,
    val subject: String,
    val message: String,
    val copy: Boolean,
    val attachments: List<GroupMailAttachment> = emptyList(),
)
