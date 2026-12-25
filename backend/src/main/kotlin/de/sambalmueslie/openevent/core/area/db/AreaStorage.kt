package de.sambalmueslie.openevent.core.area.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.area.api.Area
import de.sambalmueslie.openevent.core.area.api.AreaChangeRequest

interface AreaStorage : Storage<Long, Area, AreaChangeRequest>
