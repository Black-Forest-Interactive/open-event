package de.sambalmueslie.openevent.core.reference

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.reference.api.Reference

interface ReferenceChangeListener : BusinessObjectChangeListener<Long, Reference> {
}
