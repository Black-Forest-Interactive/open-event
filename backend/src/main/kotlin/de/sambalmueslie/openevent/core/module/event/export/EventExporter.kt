package de.sambalmueslie.openevent.core.module.event.export

import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import io.micronaut.http.server.types.files.SystemFile

interface EventExporter {
    fun exportEvents(provider: () -> Sequence<EventInfo>): SystemFile?
    fun exportEvent(info: EventInfo): SystemFile?
}
