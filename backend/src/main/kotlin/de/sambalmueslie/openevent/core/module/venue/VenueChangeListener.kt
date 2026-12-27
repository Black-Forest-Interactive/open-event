package de.sambalmueslie.openevent.core.module.venue

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.venue.api.Venue

interface VenueChangeListener : BusinessObjectChangeListener<Long, Venue> {
}