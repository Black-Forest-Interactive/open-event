package de.sambalmueslie.openevent.core.area

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.area.api.Area

interface AreaChangeListener : BusinessObjectChangeListener<Long, Area> {
}