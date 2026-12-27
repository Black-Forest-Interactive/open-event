package de.sambalmueslie.openevent.core.platform.menu

import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp

data class MenuItemDefinition(
    val app: MenuApp,
    val key: String,
    val group: String,
    val position: Int,
    val url: String,
    val text: String,
    val icon: String,
    val permissions: Set<String> = emptySet(),
    val tab: Boolean = false,
    val tabText: String = text,
    val hideable: Boolean = true
)
