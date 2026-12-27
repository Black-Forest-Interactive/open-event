package de.sambalmueslie.openevent.core.module.event.finder

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.event.finder.api.Finder

interface FinderChangeListener : BusinessObjectChangeListener<Long, Finder>
