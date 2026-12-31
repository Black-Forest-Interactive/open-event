package de.sambalmueslie.openevent.core.module.notice

import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.PORTAL_COMMUNITY
import de.sambalmueslie.openevent.core.platform.menu.MenuItemDefinition
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.PORTAL
import de.sambalmueslie.openevent.core.platform.module.BusinessModule
import jakarta.inject.Singleton

@Singleton
class NoticeModule : BusinessModule {
    companion object {
        const val KEY = "notice"
        const val ACCESS = "notice.member"
    }

    override val key = KEY
    override val activitySources = setOf(KEY)
    override val notificationSources = setOf(KEY)
    override val menuItems = listOf(
        MenuItemDefinition(PORTAL, "notice", PORTAL_COMMUNITY, 7, "/notice", "notice.title", "push_pin", setOf(ACCESS)),
    )
}
