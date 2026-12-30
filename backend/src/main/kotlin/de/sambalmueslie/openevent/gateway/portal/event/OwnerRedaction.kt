package de.sambalmueslie.openevent.gateway.portal.event

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchEntry
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchResponse
import de.sambalmueslie.openevent.core.platform.account.api.Account

/**
 * The email of the organizer is only visible to the organizer itself. Participants get in touch via the
 * contact data the organizer provides for the event.
 */
fun Event.redactOwnerFor(account: Account): Event =
    if (owner.id == account.id) this else copy(owner = owner.copy(email = ""))

fun EventSearchEntry.redactFor(account: Account): EventSearchEntry =
    if (owner.id == account.id) this
    else copy(owner = owner.copy(email = "")).let { if (publicAddress || account.confirmed != null) it else it.copy(street = "", streetNumber = "", lat = 0.0, lon = 0.0) }

fun EventSearchResponse.redactFor(account: Account): EventSearchResponse =
    copy(result = result.map { it.redactFor(account) })
