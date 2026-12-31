package de.sambalmueslie.openevent.core.module.notice

import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface NoticeEventListener {
    fun handle(actor: Account, notice: Notice, event: NoticeEvent, recipientIds: Set<Long>, reason: String)
}
