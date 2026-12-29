package de.sambalmueslie.openevent.testdata

import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateRequest

/**
 * Reusable test data for participants. Participants are created/changed through
 * ParticipantCrudService.change (or RegistrationCrudService.addParticipant), not a plain create.
 */
object ParticipantTestData {

    fun participateRequest(size: Long = 2, note: String = "note", privacyConfirmed: Boolean = true, names: List<String> = emptyList()) =
        ParticipateRequest(size, note, privacyConfirmed, names)

}
