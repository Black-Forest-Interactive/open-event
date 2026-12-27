package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.platform.module.BusinessModule
import jakarta.inject.Singleton

@Singleton
class GroupModule : BusinessModule {
    companion object {
        const val KEY = "group"
    }

    override val key = KEY
    override val activitySources = setOf("group")
    override val notificationSources = setOf("group")
}
