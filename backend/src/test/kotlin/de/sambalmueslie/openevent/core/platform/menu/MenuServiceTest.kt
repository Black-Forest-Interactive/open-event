package de.sambalmueslie.openevent.core.platform.menu

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.platform.menu.api.*
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.BACKOFFICE
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp.PORTAL
import de.sambalmueslie.openevent.core.platform.menu.db.MenuItemRepository
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@MicronautTest
class MenuServiceTest : TimeBasedTest() {

    companion object {
        private val PORTAL_ROLES = setOf("event.read", "group.read", "account.read", "address.read", "activity.read", "feedback.write", "room.book", "kids.member", "group.lineup", "song.read", "service.read", "notice.member")
        private val BACKOFFICE_ROLES = setOf(
            "site.admin",
            "event.admin", "account.admin", "category.admin", "audience.admin", "group.admin", "activity.admin", "mail.admin", "feedback.admin",
            "settings.admin", "cache.admin", "search.admin", "history.admin", "issue.admin", "metrics.admin"
        )
    }

    @Inject
    lateinit var service: MenuService

    @Inject
    lateinit var layoutService: MenuLayoutService

    @Inject
    lateinit var definitionService: MenuDefinitionService

    @Inject
    lateinit var moduleService: ModuleService

    @Inject
    lateinit var itemRepository: MenuItemRepository

    @AfterEach
    fun enableModules() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
    }

    private fun Menu.urls() = groups.map { group -> group.title to group.items.map { it.url } }
    private fun Menu.keys() = groups.flatMap { it.items }.map { it.key }
    private fun MenuLayout.keys() = groups.map { group -> group.title to group.items.map { it.key } }

    private fun MenuLayout.toRequest(change: (MenuLayoutItemChangeRequest) -> MenuLayoutItemChangeRequest = { it }) = MenuLayoutChangeRequest(
        groups.map { group -> MenuLayoutGroupChangeRequest(group.id, group.title, group.items.map { change(MenuLayoutItemChangeRequest(it.key, it.visible, it.tab)) }) }
    )

    @Test
    fun portalDefault() {
        val menu = service.getMenu(PORTAL, PORTAL_ROLES)

        assertEquals(
            listOf(
                "nav.group.main" to listOf("/event", "/finder", "/event/saved", "/event/regs", "/event/own"),
                "nav.group.community" to listOf("/group", "/team", "/lineup", "/kids", "/room", "/song", "/service", "/notice"),
                "nav.group.account" to listOf("/account", "/address", "/activity"),
                "nav.group.info" to listOf("/feedback", "/imprint"),
            ), menu.urls()
        )
        assertEquals(listOf("nav.item.discover", "nav.item.finder", "nav.item.saved", "event.board.regs"), menu.tabs.map { it.text })
        assertEquals(listOf("event", "group", "notice", "site", "worship"), menu.modules)
    }

    @Test
    fun backofficeDefault() {
        val menu = service.getMenu(BACKOFFICE, BACKOFFICE_ROLES)

        assertEquals(
            listOf(
                "nav.group.content" to listOf("/event", "/account", "/category", "/audience"),
                "nav.group.community" to listOf("/area", "/property", "/responsibility", "/site"),
                "nav.group.communication" to listOf("/activity", "/mail", "/newsletter", "/notification", "/feedback"),
                "nav.group.system" to listOf("/settings", "/module", "/cache", "/search"),
                "nav.group.monitoring" to listOf("/history", "/issue", "/metrics"),
            ), menu.urls()
        )
        assertTrue(menu.tabs.isEmpty())
    }

    @Test
    fun keysAreUniquePerApp() {
        MenuApp.entries.forEach { app ->
            val keys = definitionService.getItems(app).map { it.key }
            assertEquals(keys.toSet().size, keys.size)
        }
    }

    @Test
    fun itemsAreFilteredByPermission() {
        assertEquals(listOf("imprint"), service.getMenu(PORTAL, emptySet()).keys())
        assertEquals(listOf("group", "team", "imprint"), service.getMenu(PORTAL, setOf("group.read", "group.admin")).keys())
        assertTrue(service.getMenu(PORTAL, setOf("group.read")).tabs.isEmpty())
        assertEquals(emptyList<String>(), service.getMenu(BACKOFFICE, PORTAL_ROLES).keys())
        assertEquals(listOf("mail", "newsletter", "notification"), service.getMenu(BACKOFFICE, setOf("mail.admin")).keys())
    }

    @Test
    fun disabledModuleIsRemovedFromThePortal() {
        moduleService.setEnabled("event", false)

        val menu = service.getMenu(PORTAL, PORTAL_ROLES)
        assertEquals(listOf("group", "team", "lineup", "kids", "room", "song", "service", "notice", "account", "address", "activity", "feedback", "imprint"), menu.keys())
        assertTrue(menu.tabs.isEmpty())
        assertEquals(listOf("group", "notice", "site", "worship"), menu.modules)
    }

    @Test
    fun worshipCanBeSwitchedOff() {
        moduleService.setEnabled("worship", false)

        val menu = service.getMenu(PORTAL, PORTAL_ROLES)
        assertTrue(menu.keys().containsAll(listOf("group", "team", "room")))
        assertTrue(menu.keys().none { it in setOf("kids", "song", "service") })
        assertEquals(listOf("event", "group", "notice", "site"), menu.modules)
    }

    @Test
    fun disabledModuleIsInactiveInTheBackoffice() {
        val before = service.getMenu(BACKOFFICE, BACKOFFICE_ROLES)
        moduleService.setEnabled("group", false)

        val menu = service.getMenu(BACKOFFICE, BACKOFFICE_ROLES)
        assertEquals(before.keys(), menu.keys())
        assertEquals(listOf("area", "property", "responsibility"), menu.groups.flatMap { it.items }.filter { !it.active }.map { it.key })
        assertEquals(listOf("event", "notice", "site", "worship"), menu.modules)
    }

    @Test
    fun hiddenItemsAreNotDelivered() {
        layoutService.update(PORTAL, layoutService.getLayout(PORTAL).toRequest { if (it.key in setOf("finder", "group", "team", "lineup", "kids", "room", "song", "service", "notice")) it.copy(visible = false) else it })

        val menu = service.getMenu(PORTAL, PORTAL_ROLES)
        assertFalse("finder" in menu.keys())
        assertEquals(listOf("event", "event-saved", "event-regs"), menu.tabs.map { it.key })
        assertEquals(listOf("nav.group.main", "nav.group.account", "nav.group.info"), menu.groups.map { it.title })
        assertFalse(layoutService.getLayout(PORTAL).groups.flatMap { it.items }.single { it.key == "finder" }.visible)
    }

    @Test
    fun rearrange() {
        val backoffice = layoutService.getLayout(BACKOFFICE)
        val (main, community, account, info) = layoutService.getLayout(PORTAL).toRequest().groups
        val result = layoutService.update(
            PORTAL, MenuLayoutChangeRequest(
                listOf(
                    MenuLayoutGroupChangeRequest(null, " Neu ", community.items + account.items.reversed()),
                    main.copy(title = "Termine", items = main.items.reversed()),
                    info,
                )
            )
        )

        val expected = listOf(
            "Neu" to listOf("group", "team", "lineup", "kids", "room", "song", "service", "notice", "activity", "address", "account"),
            "Termine" to listOf("event-own", "event-regs", "event-saved", "finder", "event"),
            "nav.group.info" to listOf("feedback", "imprint"),
        )
        assertEquals(expected, result.keys())
        assertEquals(main.id, result.groups[1].id)
        assertEquals(result, layoutService.getLayout(PORTAL))
        assertEquals(expected.flatMap { it.second }, service.getMenu(PORTAL, PORTAL_ROLES).keys())
        assertEquals(backoffice, layoutService.getLayout(BACKOFFICE))

        layoutService.setup()
        assertEquals(result, layoutService.getLayout(PORTAL))
    }

    @Test
    fun resetRestoresTheDefault() {
        val default = layoutService.getLayout(PORTAL).keys()
        val request = layoutService.getLayout(PORTAL).toRequest { it.copy(visible = false, tab = false) }
        layoutService.update(PORTAL, MenuLayoutChangeRequest(listOf(MenuLayoutGroupChangeRequest(null, "all", request.groups.flatMap { it.items }))))

        val result = layoutService.reset(PORTAL)
        assertEquals(default, result.keys())
        assertTrue(result.groups.flatMap { it.items }.all { it.visible })
        assertEquals(4, result.groups.flatMap { it.items }.count { it.tab })
    }

    @Test
    fun newItemsAreAddedToTheirDefaultGroup() {
        val (main, community, account, info) = layoutService.getLayout(PORTAL).toRequest().groups
        layoutService.update(PORTAL, MenuLayoutChangeRequest(listOf(main.copy(title = "Termine"), account.copy(items = community.items + account.items), info)))
        itemRepository.deleteAll(itemRepository.findByAppOrderByPosition(PORTAL).filter { it.key == "event" || it.key == "group" })

        layoutService.setup()

        assertEquals(
            listOf(
                "Termine" to listOf("finder", "event-saved", "event-regs", "event-own", "event"),
                "nav.group.account" to listOf("team", "lineup", "kids", "room", "song", "service", "notice", "account", "address", "activity"),
                "nav.group.info" to listOf("feedback", "imprint"),
                "nav.group.community" to listOf("group"),
            ), layoutService.getLayout(PORTAL).keys()
        )
    }

    @Test
    fun invalidLayoutsAreRejected() {
        val layout = layoutService.getLayout(PORTAL)
        val request = layout.toRequest()
        val first = request.groups.first()
        val rest = request.groups.drop(1)
        val foreign = layoutService.getLayout(BACKOFFICE).groups.first().id

        fun assertRejected(vararg groups: MenuLayoutGroupChangeRequest) {
            assertThrows<InvalidRequestException> { layoutService.update(PORTAL, MenuLayoutChangeRequest(groups.toList() + rest)) }
        }
        assertRejected()
        assertRejected(first.copy(items = first.items.drop(1)))
        assertRejected(first.copy(items = first.items + first.items.first()))
        assertRejected(first.copy(items = first.items + MenuLayoutItemChangeRequest("unknown", true, false)))
        assertRejected(first.copy(title = " "))
        assertRejected(first.copy(id = foreign))
        assertRejected(first, first.copy(items = emptyList()))
        assertRejected(first.copy(items = first.items.map { it.copy(tab = true) }))
        assertEquals(layout, layoutService.getLayout(PORTAL))
    }

    @Test
    fun moduleEntryCannotBeHidden() {
        val request = layoutService.getLayout(BACKOFFICE).toRequest { if (it.key == "module") it.copy(visible = false) else it }

        assertThrows<InvalidRequestException> { layoutService.update(BACKOFFICE, request) }
        assertEquals(listOf("module"), layoutService.getLayout(BACKOFFICE).groups.flatMap { it.items }.filter { !it.hideable }.map { it.key })
    }
}
