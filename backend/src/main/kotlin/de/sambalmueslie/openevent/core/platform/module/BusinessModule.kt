package de.sambalmueslie.openevent.core.platform.module

import de.sambalmueslie.openevent.core.platform.menu.MenuItemDefinition

interface BusinessModule {
    val key: String
    val activitySources: Set<String>
    val notificationSources: Set<String>
    val menuItems: List<MenuItemDefinition>
}
