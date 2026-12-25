package de.sambalmueslie.openevent.core.property

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.property.api.Property

interface PropertyChangeListener : BusinessObjectChangeListener<Long, Property> {
}