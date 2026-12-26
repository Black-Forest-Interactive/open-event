package de.sambalmueslie.openevent.core.reference.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.reference.api.Reference
import de.sambalmueslie.openevent.core.reference.api.ReferenceChangeRequest

interface ReferenceStorage : Storage<Long, Reference, ReferenceChangeRequest>
