package de.sambalmueslie.openevent.gateway.portal.registration

import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateResponse
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.gateway.portal.event.redactOwnerFor

private val ANONYMOUS = AccountInfo(0, "", "", "", "", "", "")

/**
 * Personal data of other participants is only visible to the organizer. Everybody else gets the own entry
 * and anonymous entries (size / waiting list / rank) to calculate the occupancy. The email of the organizer is removed too.
 */
fun List<Participant>.redactFor(accountId: Long): List<Participant> =
    map { if (it.author.id == accountId) it else it.copy(note = "", author = ANONYMOUS, trust = ParticipantTrust.ACCEPTED) }

fun EventInfo.redactFor(account: Account): EventInfo =
    if (event.owner.id == account.id) this
    else copy(event = event.redactOwnerFor(account), location = getLocationFor(account), registration = registration?.copy(participants = registration.participants.redactFor(account.id)))

private fun EventInfo.getLocationFor(account: Account): Location? {
    val location = location ?: return null
    if (location.publicAddress || account.confirmed != null) return location
    val accepted = registration?.participants.orEmpty().any { it.author.id == account.id && it.trust != ParticipantTrust.OPEN }
    return if (accepted) location else location.hideAddress()
}

fun ParticipateResponse.redactFor(account: Account): ParticipateResponse =
    copy(participants = participants.redactFor(account.id))
