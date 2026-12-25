package de.sambalmueslie.openevent.core.group

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.group.api.Group

interface GroupChangeListener : BusinessObjectChangeListener<Long, Group> {
}