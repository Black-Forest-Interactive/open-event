package de.sambalmueslie.openevent.core.platform.menu.api

import io.micronaut.serde.annotation.Serdeable

@Serdeable
data class Menu(
    val groups: List<MenuGroup>,
    val tabs: List<MenuEntry>,
    val modules: List<String>
)

@Serdeable
data class MenuGroup(
    val title: String,
    val items: List<MenuEntry>
)

@Serdeable
data class MenuEntry(
    val key: String,
    val url: String,
    val text: String,
    val icon: String,
    val active: Boolean
)
