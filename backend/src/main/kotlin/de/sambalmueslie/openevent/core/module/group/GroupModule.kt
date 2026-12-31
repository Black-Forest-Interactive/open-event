package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.BACKOFFICE_COMMUNITY
import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.PORTAL_COMMUNITY
import de.sambalmueslie.openevent.core.platform.menu.MenuItemDefinition
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.BACKOFFICE
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.PORTAL
import de.sambalmueslie.openevent.core.platform.module.BusinessModule
import jakarta.inject.Singleton

@Singleton
class GroupModule : BusinessModule {
    companion object {
        const val KEY = "group"
    }

    override val key = KEY
    override val activitySources = setOf("group", "room")
    override val notificationSources = setOf("group", "room")
    override val menuItems = listOf(
        MenuItemDefinition(PORTAL, "group", PORTAL_COMMUNITY, 0, "/group", "group.title", "diversity_3", setOf("group.read")),
        MenuItemDefinition(PORTAL, "team", PORTAL_COMMUNITY, 1, "/team", "team.title", "groups", setOf("group.read", GroupMenuPermissionProvider.SITE_ACCESS)),
        MenuItemDefinition(PORTAL, "lineup", PORTAL_COMMUNITY, 2, "/lineup", "lineup.title", "assignment_ind", setOf(GroupMenuPermissionProvider.LINEUP_ACCESS)),
        MenuItemDefinition(PORTAL, "room", PORTAL_COMMUNITY, 4, "/room", "room.title", "meeting_room", RoomMenuPermissionProvider.ROLES.map { it.key }.toSet()),

        MenuItemDefinition(BACKOFFICE, "group", BACKOFFICE_COMMUNITY, 0, "/group", "group.title", "group_work", setOf("group.admin")),
        MenuItemDefinition(BACKOFFICE, "area", BACKOFFICE_COMMUNITY, 1, "/area", "area.type", "map", setOf("group.admin")),
        MenuItemDefinition(BACKOFFICE, "property", BACKOFFICE_COMMUNITY, 2, "/property", "property.type", "tune", setOf("group.admin")),
        MenuItemDefinition(BACKOFFICE, "responsibility", BACKOFFICE_COMMUNITY, 3, "/responsibility", "responsibility.type", "assignment_ind", setOf("group.admin")),
    )
}
