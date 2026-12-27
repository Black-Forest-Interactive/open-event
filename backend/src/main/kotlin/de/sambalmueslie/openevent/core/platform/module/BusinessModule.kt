package de.sambalmueslie.openevent.core.platform.module

interface BusinessModule {
    val key: String
    val activitySources: Set<String>
    val notificationSources: Set<String>
}
