package de.sambalmueslie.openevent.core.base.area.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest

interface AreaStorage : Storage<Long, Area, AreaChangeRequest>
