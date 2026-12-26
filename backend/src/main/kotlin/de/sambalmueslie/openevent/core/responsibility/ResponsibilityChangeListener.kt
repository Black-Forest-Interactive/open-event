package de.sambalmueslie.openevent.core.responsibility

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.responsibility.api.Responsibility

interface ResponsibilityChangeListener : BusinessObjectChangeListener<Long, Responsibility> {
}