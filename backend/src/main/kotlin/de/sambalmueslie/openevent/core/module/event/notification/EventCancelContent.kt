package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.core.module.event.api.Event

data class EventCancelContent(val event: Event, val reason: String)