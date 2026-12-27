package de.sambalmueslie.openevent.core.base.property.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.property.api.Property
import de.sambalmueslie.openevent.core.base.property.api.PropertyChangeRequest

interface PropertyStorage : Storage<Long, Property, PropertyChangeRequest>
