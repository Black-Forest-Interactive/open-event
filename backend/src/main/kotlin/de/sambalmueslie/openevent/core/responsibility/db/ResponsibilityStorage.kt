package de.sambalmueslie.openevent.core.responsibility.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.responsibility.api.ResponsibilityChangeRequest

interface ResponsibilityStorage : Storage<Long, Responsibility, ResponsibilityChangeRequest>
