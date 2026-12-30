package de.sambalmueslie.openevent.core.module.event.participant.review

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.platform.account.api.Account

data class ParticipantReview(
    val owner: Account,
    val event: Event,
    val registration: Registration,
    val participant: Participant,
    val decidable: Boolean,
)
