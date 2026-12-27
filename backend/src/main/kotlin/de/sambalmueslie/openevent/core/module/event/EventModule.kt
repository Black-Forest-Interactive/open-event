package de.sambalmueslie.openevent.core.module.event

import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.BACKOFFICE_COMMUNICATION
import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.BACKOFFICE_CONTENT
import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.BACKOFFICE_MONITORING
import de.sambalmueslie.openevent.core.platform.menu.MenuDefinitionService.Companion.PORTAL_MAIN
import de.sambalmueslie.openevent.core.platform.menu.MenuItemDefinition
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.BACKOFFICE
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.PORTAL
import de.sambalmueslie.openevent.core.platform.module.BusinessModule
import jakarta.inject.Singleton

@Singleton
class EventModule : BusinessModule {
    companion object {
        const val KEY = "event"
    }

    override val key = KEY
    override val activitySources = setOf("event", "registration")
    override val notificationSources = setOf("event", "registration", "announcement", "external", "newsletter")
    override val menuItems = listOf(
        MenuItemDefinition(PORTAL, "event", PORTAL_MAIN, 0, "/event", "nav.item.discover", "explore", setOf("event.read"), tab = true),
        MenuItemDefinition(PORTAL, "finder", PORTAL_MAIN, 1, "/finder", "nav.item.finder", "swipe", setOf("event.read"), tab = true),
        MenuItemDefinition(PORTAL, "event-saved", PORTAL_MAIN, 2, "/event/saved", "nav.item.saved", "bookmark", setOf("event.read"), tab = true),
        MenuItemDefinition(PORTAL, "event-regs", PORTAL_MAIN, 3, "/event/regs", "nav.item.regs", "event_available", setOf("event.read"), tab = true, tabText = "event.board.regs"),
        MenuItemDefinition(PORTAL, "event-own", PORTAL_MAIN, 4, "/event/own", "nav.item.own", "campaign", setOf("event.read")),

        MenuItemDefinition(BACKOFFICE, "event", BACKOFFICE_CONTENT, 0, "/event", "event.type", "event_note", setOf("event.admin")),
        MenuItemDefinition(BACKOFFICE, "newsletter", BACKOFFICE_COMMUNICATION, 2, "/newsletter", "newsletter.type", "mark_email_read", setOf("mail.admin")),
        MenuItemDefinition(BACKOFFICE, "history", BACKOFFICE_MONITORING, 0, "/history", "history.type", "history", setOf("history.admin")),
    )
}
