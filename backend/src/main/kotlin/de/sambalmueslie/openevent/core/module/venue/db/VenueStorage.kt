package de.sambalmueslie.openevent.core.module.venue.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.venue.api.Venue
import de.sambalmueslie.openevent.core.module.venue.api.VenueChangeRequest

interface VenueStorage : Storage<Long, Venue, VenueChangeRequest>
