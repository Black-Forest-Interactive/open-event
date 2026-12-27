package de.sambalmueslie.openevent.core.module.event.share

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.event.share.api.Share
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface ShareChangeListener : BusinessObjectChangeListener<String, Share> {
    fun enabledChanged(actor: Account, share: Share)

}
