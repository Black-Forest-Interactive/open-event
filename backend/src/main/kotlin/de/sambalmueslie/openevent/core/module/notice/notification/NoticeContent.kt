package de.sambalmueslie.openevent.core.module.notice.notification

import de.sambalmueslie.openevent.core.module.notice.api.Notice

data class NoticeContent(
    val notice: Notice,
    val name: String,
    val author: String,
    val reason: String,
    val expires: String,
    val link: String,
)
