package de.sambalmueslie.openevent.core.platform.module

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.platform.activity.handler.ActivityHandler
import de.sambalmueslie.openevent.core.platform.activity.handler.BaseActivityHandler
import de.sambalmueslie.openevent.core.platform.module.api.ModuleInfo
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.settings.api.SettingChangeRequest
import de.sambalmueslie.openevent.infrastructure.settings.api.ValueType
import io.micronaut.context.BeanContext
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@MicronautTest
class ModuleServiceTest : TimeBasedTest() {

    companion object {
        private val LINKED = mapOf("kids" to "group")
    }

    @Inject
    lateinit var service: ModuleService

    @Inject
    lateinit var settingsService: SettingsService

    @Inject
    lateinit var modules: List<BusinessModule>

    @Inject
    lateinit var context: BeanContext

    @AfterEach
    fun removeSettings() {
        modules.forEach { module -> settingsService.findByKey("module.${module.key}.enabled")?.let { settingsService.delete(it.id) } }
    }

    @Test
    fun modulesAreEnabledByDefault() {
        assertEquals(listOf(ModuleInfo("event", true), ModuleInfo("group", true), ModuleInfo("site", true)), service.getAll())
        assertEquals(emptySet<String>(), service.getDisabledActivitySources())
        assertTrue(service.isNotificationEnabled("event.create"))
    }

    @Test
    fun disableAndEnable() {
        assertEquals(ModuleInfo("group", false), service.setEnabled("group", false))

        assertFalse(service.isEnabled("group"))
        assertTrue(service.isEnabled("event"))
        assertEquals(setOf("group", "room"), service.getDisabledActivitySources())
        assertFalse(service.isNotificationEnabled("group.announcement.added"))
        assertFalse(service.isNotificationEnabled("room.booking.requested"))
        assertTrue(service.isNotificationEnabled("event.create"))

        assertEquals(ModuleInfo("group", true), service.setEnabled("group", true))
        assertTrue(service.isEnabled("group"))
        assertEquals(emptySet<String>(), service.getDisabledActivitySources())
    }

    @Test
    fun unknownModuleIsRejected() {
        assertNull(service.setEnabled("unknown", false))
        assertNull(settingsService.findByKey("module.unknown.enabled"))
    }

    @Test
    fun changesViaTheSettingsApplyImmediately() {
        service.setEnabled("group", false)
        val setting = settingsService.findByKey("module.group.enabled")!!

        settingsService.update(setting.id, SettingChangeRequest(setting.key, true, ValueType.BOOLEAN))
        assertTrue(service.isEnabled("group"))

        service.setEnabled("group", false)
        assertFalse(service.isEnabled("group"))
        settingsService.delete(setting.id)
        assertTrue(service.isEnabled("group"))
    }

    @Test
    fun allNotificationTypesOfAModuleAreCovered() {
        context.getBeansOfType(NotificationHandler::class.java).forEach { handler ->
            val expected = getModule(handler)
            handler.getTypes().forEach { type ->
                val owner = modules.find { type.key.substringBefore('.') in it.notificationSources }
                assertEquals(expected, owner, "${handler.javaClass.simpleName} ${type.key}")
            }
        }
    }

    @Test
    fun allActivitySourcesOfAModuleAreCovered() {
        context.getBeansOfType(ActivityHandler::class.java).filterIsInstance<BaseActivityHandler>().forEach { handler ->
            assertEquals(getModule(handler), modules.find { handler.getSourceKey() in it.activitySources }, handler.javaClass.simpleName)
        }
    }

    private fun getModule(handler: Any): BusinessModule? {
        val key = handler.javaClass.packageName.substringAfter(".core.module.", "").substringBefore('.')
        return modules.find { it.key == (LINKED[key] ?: key) }
    }
}
