package de.sambalmueslie.openevent.core.platform.menu.api

import io.micronaut.serde.annotation.Serdeable

@Serdeable
data class MenuLayoutChangeRequest(
    val groups: List<MenuLayoutGroupChangeRequest>
)

@Serdeable
data class MenuLayoutGroupChangeRequest(
    val id: Long?,
    val title: String,
    val items: List<MenuLayoutItemChangeRequest>
)

@Serdeable
data class MenuLayoutItemChangeRequest(
    val key: String,
    val visible: Boolean,
    val tab: Boolean
)
