package de.sambalmueslie.openevent.core.module.site.venue

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue

interface VenueChangeListener : BusinessObjectChangeListener<Long, Venue>
