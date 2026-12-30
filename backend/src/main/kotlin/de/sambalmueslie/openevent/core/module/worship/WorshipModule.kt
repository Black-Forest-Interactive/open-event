package de.sambalmueslie.openevent.core.module.worship

import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.PORTAL_COMMUNITY
import de.sambalmueslie.openevent.core.platform.menu.MenuItemDefinition
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.PORTAL
import de.sambalmueslie.openevent.core.platform.module.BusinessModule
import jakarta.inject.Singleton

@Singleton
class WorshipModule : BusinessModule {
    companion object {
        const val KEY = "worship"
        const val KIDS_ACCESS = "kids.member"
    }

    override val key = KEY
    override val activitySources = emptySet<String>()
    override val notificationSources = setOf("kids")
    override val menuItems = listOf(
        MenuItemDefinition(PORTAL, "kids", PORTAL_COMMUNITY, 3, "/kids", "kids.title", "child_care", setOf(KIDS_ACCESS)),
        MenuItemDefinition(PORTAL, "song", PORTAL_COMMUNITY, 5, "/song", "song.title", "library_music", setOf(SiteRole.SONG_READ.key, SiteRole.SONG_MANAGE.key)),
        MenuItemDefinition(PORTAL, "service", PORTAL_COMMUNITY, 6, "/service", "worship.title", "church", setOf(SiteRole.SERVICE_READ.key, SiteRole.SERVICE_MANAGE.key)),
    )
}
