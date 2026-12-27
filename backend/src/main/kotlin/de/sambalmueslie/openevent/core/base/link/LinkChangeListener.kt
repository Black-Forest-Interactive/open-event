package de.sambalmueslie.openevent.core.base.link

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.link.api.Link
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface LinkChangeListener : BusinessObjectChangeListener<String, Link> {
    fun enabledChanged(actor: Account, link: Link)

}