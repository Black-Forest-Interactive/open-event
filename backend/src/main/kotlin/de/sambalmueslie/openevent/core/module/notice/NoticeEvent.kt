package de.sambalmueslie.openevent.core.module.notice

enum class NoticeEvent(val key: String) {
    REQUESTED("notice.requested"),
    PUBLISHED("notice.published"),
    REJECTED("notice.rejected"),
    EXPIRED("notice.expired"),
    REPORTED("notice.reported")
}
