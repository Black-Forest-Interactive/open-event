package de.sambalmueslie.openevent.core.module.event.location

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.event.location.api.Location

interface LocationChangeListener : BusinessObjectChangeListener<Long, Location>
