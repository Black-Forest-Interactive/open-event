package de.sambalmueslie.openevent.core.module.event.ticket

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface TicketScanPermission {
    fun canScan(event: Event, account: Account): Boolean
}
