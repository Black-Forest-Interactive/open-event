package de.sambalmueslie.openevent.core.venue

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.venue.api.Venue

interface VenueChangeListener : BusinessObjectChangeListener<Long, Venue> {
}