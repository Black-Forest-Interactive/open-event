package de.sambalmueslie.openevent.core.module.event.export

import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class EventSquarePdfExporter(
    settingsService: SettingsService,
    timeProvider: TimeProvider
) : BasePdfExporter("templates/event-square-v1.vm", settingsService, timeProvider, logger) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(EventSquarePdfExporter::class.java)
    }
}
