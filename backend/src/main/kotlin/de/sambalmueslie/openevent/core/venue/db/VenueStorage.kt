package de.sambalmueslie.openevent.core.venue.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.venue.api.Venue
import de.sambalmueslie.openevent.core.venue.api.VenueChangeRequest

interface VenueStorage : Storage<Long, Venue, VenueChangeRequest>
