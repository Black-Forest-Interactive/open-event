package de.sambalmueslie.openevent.core.platform.menu

import de.sambalmueslie.openevent.core.platform.menu.api.Menu
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import de.sambalmueslie.openevent.core.platform.menu.api.MenuEntry
import de.sambalmueslie.openevent.core.platform.menu.api.MenuGroup
import de.sambalmueslie.openevent.core.platform.menu.api.MenuLayoutItem
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import jakarta.inject.Singleton

@Singleton
class MenuService(
    private val layoutService: MenuLayoutService,
    private val definitionService: MenuDefinitionService,
    private val moduleService: ModuleService,
) {

    fun getMenu(app: MenuApp, permissions: Set<String>): Menu {
        val accessible = definitionService.getItems(app).filter { it.permissions.isEmpty() || it.permissions.any { p -> p in permissions } }.associateBy { it.key }
        val groups = layoutService.getLayout(app).groups
            .map { group -> group.copy(items = group.items.filter { it.key in accessible && it.visible && (it.active || app == MenuApp.BACKOFFICE) }) }
            .filter { it.items.isNotEmpty() }

        return Menu(
            groups.map { group -> MenuGroup(group.title, group.items.map { convert(it, it.text) }) },
            groups.flatMap { it.items }.filter { it.tab }.map { convert(it, accessible.getValue(it.key).tabText) },
            moduleService.getAll().filter { it.enabled }.map { it.key }
        )
    }

    private fun convert(item: MenuLayoutItem, text: String) = MenuEntry(item.key, item.url, text, item.icon, item.active)
}
