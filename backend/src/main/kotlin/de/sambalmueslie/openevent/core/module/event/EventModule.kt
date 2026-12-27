package de.sambalmueslie.openevent.core.module.event

import de.sambalmueslie.openevent.core.platform.module.BusinessModule
import jakarta.inject.Singleton

@Singleton
class EventModule : BusinessModule {
    companion object {
        const val KEY = "event"
    }

    override val key = KEY
    override val activitySources = setOf("event", "registration")
    override val notificationSources = setOf("event", "registration", "announcement", "external", "newsletter")
}
