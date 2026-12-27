package de.sambalmueslie.openevent.core.module.event.registration.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationChangeRequest

interface RegistrationStorage : Storage<Long, Registration, RegistrationChangeRequest> {
    fun create(request: RegistrationChangeRequest, event: Event): Registration
    fun findByEvent(event: Event): Registration?
    fun findByEventIds(eventIds: Set<Long>): List<Registration>
}
