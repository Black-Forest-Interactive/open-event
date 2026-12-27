package de.sambalmueslie.openevent.core.base.reference

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.reference.api.Reference

interface ReferenceChangeListener : BusinessObjectChangeListener<Long, Reference> {
}
