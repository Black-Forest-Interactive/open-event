package de.sambalmueslie.openevent.core.platform.menu

import de.sambalmueslie.openevent.core.platform.menu.api.*
import de.sambalmueslie.openevent.core.platform.menu.db.MenuGroupData
import de.sambalmueslie.openevent.core.platform.menu.db.MenuGroupRepository
import de.sambalmueslie.openevent.core.platform.menu.db.MenuItemData
import de.sambalmueslie.openevent.core.platform.menu.db.MenuItemRepository
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
open class MenuLayoutService(
    private val groupRepository: MenuGroupRepository,
    private val itemRepository: MenuItemRepository,
    private val definitionService: MenuDefinitionService,
    private val moduleService: ModuleService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(MenuLayoutService::class.java)
        private const val MAX_TABS = 4
        private const val MAX_TITLE_LENGTH = 255
    }

    @Transactional
    open fun setup() {
        MenuApp.entries.forEach { createMissingItems(it) }
    }

    @Transactional
    open fun getLayout(app: MenuApp): MenuLayout {
        val definitions = definitionService.getItems(app).associateBy { it.key }
        val items = itemRepository.findByAppOrderByPosition(app).groupBy { it.groupId }
        val groups = groupRepository.findByAppOrderByPosition(app).map { group ->
            MenuLayoutGroup(group.id, group.title, items[group.id].orEmpty().mapNotNull { item -> definitions[item.key]?.let { convert(it, item) } })
        }
        return MenuLayout(groups)
    }

    @Transactional
    open fun update(app: MenuApp, request: MenuLayoutChangeRequest): MenuLayout {
        val groups = groupRepository.findByAppOrderByPosition(app).associateBy { it.id }
        isValid(app, request, groups.keys)

        val items = itemRepository.findByAppOrderByPosition(app).associateBy { it.key }
        request.groups.forEachIndexed { groupPosition, groupRequest ->
            val group = save(app, groups[groupRequest.id], groupRequest, groupPosition)
            groupRequest.items.forEachIndexed { position, item -> save(app, items[item.key], item, group, position) }
        }

        val itemKeys = request.groups.flatMap { it.items }.map { it.key }.toSet()
        itemRepository.deleteAll(items.values.filter { it.key !in itemKeys })
        val groupIds = request.groups.mapNotNull { it.id }.toSet()
        groupRepository.deleteAll(groups.values.filter { it.id !in groupIds })
        logger.info("[$app] menu layout updated")
        return getLayout(app)
    }

    @Transactional
    open fun reset(app: MenuApp): MenuLayout {
        itemRepository.deleteByApp(app)
        groupRepository.deleteByApp(app)
        createMissingItems(app)
        logger.info("[$app] menu layout reset")
        return getLayout(app)
    }

    private fun createMissingItems(app: MenuApp) {
        val items = itemRepository.findByAppOrderByPosition(app).toMutableList()
        val groups = groupRepository.findByAppOrderByPosition(app).toMutableList()
        val existing = items.map { it.key }.toSet()
        definitionService.getItems(app).filter { it.key !in existing }.forEach { definition ->
            val group = groups.find { it.key == definition.group }
                ?: createGroup(app, definition.group, definition.group, groups.nextPosition { it.position }).also { groups.add(it) }
            val position = items.filter { it.groupId == group.id }.nextPosition { it.position }
            val tab = definition.tab && items.count { it.tab } < MAX_TABS
            items.add(itemRepository.save(MenuItemData(0, app, definition.key, group.id, position, true, tab, timeProvider.now())))
        }
    }

    private fun <T> List<T>.nextPosition(position: (T) -> Int): Int = (maxOfOrNull(position) ?: -1) + 1

    private fun createGroup(app: MenuApp, key: String?, title: String, position: Int): MenuGroupData {
        return groupRepository.save(MenuGroupData(0, app, key, title, position, timeProvider.now()))
    }

    private fun save(app: MenuApp, existing: MenuGroupData?, request: MenuLayoutGroupChangeRequest, position: Int): MenuGroupData {
        val title = request.title.trim()
        if (existing == null) return createGroup(app, null, title, position)
        return groupRepository.update(existing.update(title, position, timeProvider.now()))
    }

    private fun save(app: MenuApp, existing: MenuItemData?, request: MenuLayoutItemChangeRequest, group: MenuGroupData, position: Int) {
        val now = timeProvider.now()
        if (existing == null) itemRepository.save(MenuItemData(0, app, request.key, group.id, position, request.visible, request.tab, now))
        else itemRepository.update(existing.update(group.id, position, request.visible, request.tab, now))
    }

    private fun isValid(app: MenuApp, request: MenuLayoutChangeRequest, groupIds: Set<Long>) {
        if (request.groups.any { it.title.isBlank() || it.title.length > MAX_TITLE_LENGTH }) throw InvalidRequestException("Group title must have 1 to $MAX_TITLE_LENGTH characters")
        val requestedIds = request.groups.mapNotNull { it.id }
        if (requestedIds.size != requestedIds.toSet().size || !groupIds.containsAll(requestedIds)) throw InvalidRequestException("Group ids are unknown or not unique")

        val items = request.groups.flatMap { it.items }
        val definitions = definitionService.getItems(app)
        if (items.map { it.key }.sorted() != definitions.map { it.key }.sorted()) throw InvalidRequestException("Every menu item must be assigned exactly once")
        if (items.count { it.tab } > MAX_TABS) throw InvalidRequestException("At most $MAX_TABS tabs are allowed")
        val required = definitions.filter { !it.hideable }.map { it.key }.toSet()
        if (items.any { it.key in required && !it.visible }) throw InvalidRequestException("Items $required cannot be hidden")
    }

    private fun convert(definition: MenuItemDefinition, item: MenuItemData): MenuLayoutItem {
        val module = definitionService.getModule(definition)
        return MenuLayoutItem(
            definition.key,
            definition.url,
            definition.text,
            definition.icon,
            module,
            module == null || moduleService.isEnabled(module),
            item.visible || !definition.hideable,
            item.tab,
            definition.hideable
        )
    }
}
