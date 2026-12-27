package de.sambalmueslie.openevent.core.module.event.location

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.location.api.LocationChangeRequest

interface EventLocationProvider {
    fun getLocation(event: Event): LocationChangeRequest?
}
