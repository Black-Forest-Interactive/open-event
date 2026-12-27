package de.sambalmueslie.openevent.core.module.event

import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.platform.search.common.SearchUpdateListener

fun interface EventSearchListener : SearchUpdateListener<EventInfo>