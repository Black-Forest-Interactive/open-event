package de.sambalmueslie.openevent.core.module.site

import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.BACKOFFICE_COMMUNITY
import de.sambalmueslie.openevent.core.platform.menu.MenuItemDefinition
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.BACKOFFICE
import de.sambalmueslie.openevent.core.platform.module.BusinessModule
import jakarta.inject.Singleton

@Singleton
class SiteModule : BusinessModule {
    companion object {
        const val KEY = "site"
    }

    override val key = KEY
    override val activitySources = emptySet<String>()
    override val notificationSources = emptySet<String>()
    override val menuItems = listOf(
        MenuItemDefinition(BACKOFFICE, "site", BACKOFFICE_COMMUNITY, 4, "/site", "site.type", "church", setOf("site.admin")),
    )
}
