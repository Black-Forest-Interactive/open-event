package de.sambalmueslie.openevent.core.base.reference.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest

interface ReferenceStorage : Storage<Long, Reference, ReferenceChangeRequest>
