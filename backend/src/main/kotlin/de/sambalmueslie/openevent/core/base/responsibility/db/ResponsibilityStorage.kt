package de.sambalmueslie.openevent.core.base.responsibility.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest

interface ResponsibilityStorage : Storage<Long, Responsibility, ResponsibilityChangeRequest>
