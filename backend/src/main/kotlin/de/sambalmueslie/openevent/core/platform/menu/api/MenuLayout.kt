package de.sambalmueslie.openevent.core.platform.menu.api

import io.micronaut.serde.annotation.Serdeable

@Serdeable
data class MenuLayout(
    val groups: List<MenuLayoutGroup>
)

@Serdeable
data class MenuLayoutGroup(
    val id: Long,
    val title: String,
    val items: List<MenuLayoutItem>
)

@Serdeable
data class MenuLayoutItem(
    val key: String,
    val url: String,
    val text: String,
    val icon: String,
    val module: String?,
    val active: Boolean,
    val visible: Boolean,
    val tab: Boolean,
    val hideable: Boolean
)
