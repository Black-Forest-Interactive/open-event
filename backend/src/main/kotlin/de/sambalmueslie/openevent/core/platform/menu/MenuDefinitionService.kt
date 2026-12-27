package de.sambalmueslie.openevent.core.platform.menu

import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.BACKOFFICE
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.PORTAL
import de.sambalmueslie.openevent.core.platform.module.BusinessModule
import jakarta.inject.Singleton

@Singleton
class MenuDefinitionService(modules: List<BusinessModule>) {

    companion object {
        const val PORTAL_MAIN = "nav.group.main"
        const val PORTAL_COMMUNITY = "nav.group.community"
        const val PORTAL_ACCOUNT = "nav.group.account"
        const val PORTAL_INFO = "nav.group.info"

        const val BACKOFFICE_CONTENT = "nav.group.content"
        const val BACKOFFICE_COMMUNITY = "nav.group.community"
        const val BACKOFFICE_COMMUNICATION = "nav.group.communication"
        const val BACKOFFICE_SYSTEM = "nav.group.system"
        const val BACKOFFICE_MONITORING = "nav.group.monitoring"

        private val GROUPS = mapOf(
            PORTAL to listOf(PORTAL_MAIN, PORTAL_COMMUNITY, PORTAL_ACCOUNT, PORTAL_INFO),
            BACKOFFICE to listOf(BACKOFFICE_CONTENT, BACKOFFICE_COMMUNITY, BACKOFFICE_COMMUNICATION, BACKOFFICE_SYSTEM, BACKOFFICE_MONITORING)
        )

        private val ITEMS = listOf(
            MenuItemDefinition(PORTAL, "account", PORTAL_ACCOUNT, 0, "/account", "account.type", "person", setOf("account.read")),
            MenuItemDefinition(PORTAL, "address", PORTAL_ACCOUNT, 1, "/address", "address.title", "contact_mail", setOf("address.read")),
            MenuItemDefinition(PORTAL, "activity", PORTAL_ACCOUNT, 2, "/activity", "activity.title", "notifications", setOf("activity.read")),
            MenuItemDefinition(PORTAL, "feedback", PORTAL_INFO, 0, "/feedback", "feedback.title", "feedback", setOf("feedback.write")),
            MenuItemDefinition(PORTAL, "imprint", PORTAL_INFO, 1, "/imprint", "imprint.title", "policy"),

            MenuItemDefinition(BACKOFFICE, "account", BACKOFFICE_CONTENT, 1, "/account", "account.admin", "manage_accounts", setOf("account.admin")),
            MenuItemDefinition(BACKOFFICE, "category", BACKOFFICE_CONTENT, 2, "/category", "category.type", "label", setOf("category.admin")),
            MenuItemDefinition(BACKOFFICE, "audience", BACKOFFICE_CONTENT, 3, "/audience", "audience.type", "groups", setOf("audience.admin")),
            MenuItemDefinition(BACKOFFICE, "activity", BACKOFFICE_COMMUNICATION, 0, "/activity", "activity.title", "notifications", setOf("activity.admin")),
            MenuItemDefinition(BACKOFFICE, "mail", BACKOFFICE_COMMUNICATION, 1, "/mail", "mail.type", "email", setOf("mail.admin")),
            MenuItemDefinition(BACKOFFICE, "notification", BACKOFFICE_COMMUNICATION, 3, "/notification", "notification.type", "notifications_active", setOf("mail.admin")),
            MenuItemDefinition(BACKOFFICE, "feedback", BACKOFFICE_COMMUNICATION, 4, "/feedback", "feedback.type", "feedback", setOf("feedback.admin")),
            MenuItemDefinition(BACKOFFICE, "settings", BACKOFFICE_SYSTEM, 0, "/settings", "settings.type", "settings_applications", setOf("settings.admin")),
            MenuItemDefinition(BACKOFFICE, "module", BACKOFFICE_SYSTEM, 1, "/module", "module.type", "dashboard_customize", setOf("settings.admin"), hideable = false),
            MenuItemDefinition(BACKOFFICE, "cache", BACKOFFICE_SYSTEM, 2, "/cache", "cache.type", "memory", setOf("cache.admin")),
            MenuItemDefinition(BACKOFFICE, "search", BACKOFFICE_SYSTEM, 3, "/search", "search.type", "manage_search", setOf("search.admin")),
            MenuItemDefinition(BACKOFFICE, "issue", BACKOFFICE_MONITORING, 1, "/issue", "issue.type", "bug_report", setOf("issue.admin")),
            MenuItemDefinition(BACKOFFICE, "metrics", BACKOFFICE_MONITORING, 2, "/metrics", "metrics.type", "monitoring", setOf("metrics.admin")),
        )
    }

    private val items = ITEMS + modules.flatMap { it.menuItems }
    private val moduleKeys = modules.flatMap { module -> module.menuItems.map { Pair(it.app, it.key) to module.key } }.toMap()

    fun getItems(app: MenuApp): List<MenuItemDefinition> {
        val groups = GROUPS.getValue(app)
        return items.filter { it.app == app }.sortedWith(compareBy({ groups.indexOf(it.group) }, { it.position }))
    }

    fun getModule(item: MenuItemDefinition): String? {
        return moduleKeys[Pair(item.app, item.key)]
    }
}
