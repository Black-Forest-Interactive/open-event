package de.sambalmueslie.openevent.core.module.site.room

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.site.room.api.Room

interface RoomChangeListener : BusinessObjectChangeListener<Long, Room>
