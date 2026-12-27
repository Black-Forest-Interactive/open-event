package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantData
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.share.api.Share

data class ExternalParticipantEventContent(
    val share: Share,
    val event: Event,
    val registration: Registration,
    val participant: ExternalParticipantData
)
