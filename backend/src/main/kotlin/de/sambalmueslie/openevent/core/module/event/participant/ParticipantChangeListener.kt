package de.sambalmueslie.openevent.core.module.event.participant

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant

interface ParticipantChangeListener : BusinessObjectChangeListener<Long, Participant>
