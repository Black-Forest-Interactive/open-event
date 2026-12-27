package de.sambalmueslie.openevent.core.base.property

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.property.api.Property

interface PropertyChangeListener : BusinessObjectChangeListener<Long, Property> {
}