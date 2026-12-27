package de.sambalmueslie.openevent.core.base.responsibility

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility

interface ResponsibilityChangeListener : BusinessObjectChangeListener<Long, Responsibility> {
}