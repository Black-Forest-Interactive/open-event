package de.sambalmueslie.openevent.core.module.event.participant.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantChangeRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantDetails
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface ParticipantStorage : Storage<Long, Participant, ParticipantChangeRequest> {
    fun create(request: ParticipantChangeRequest, author: Account, registration: Registration): Participant
    fun get(registration: Registration): List<Participant>
    fun findByAccount(registration: Registration, account: Account): Participant?
    fun get(registration: List<Registration>): Map<Registration, List<Participant>>
    fun getDetails(registration: Registration): List<ParticipantDetails>
    fun setTrust(id: Long, value: ParticipantTrust): Participant?
}
