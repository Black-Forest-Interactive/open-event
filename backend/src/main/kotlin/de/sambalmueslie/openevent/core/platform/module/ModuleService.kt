package de.sambalmueslie.openevent.core.platform.module

import de.sambalmueslie.openevent.core.platform.module.api.ModuleInfo
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.settings.api.SettingChangeRequest
import de.sambalmueslie.openevent.infrastructure.settings.api.ValueType
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class ModuleService(
    private val modules: List<BusinessModule>,
    private val settingsService: SettingsService,
) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ModuleService::class.java)
    }

    fun getAll(): List<ModuleInfo> {
        return modules.map { ModuleInfo(it.key, isEnabled(it.key)) }.sortedBy { it.key }
    }

    fun isEnabled(key: String): Boolean {
        return settingsService.findByKey(getSettingKey(key))?.value as? Boolean ?: true
    }

    fun setEnabled(key: String, enabled: Boolean): ModuleInfo? {
        if (modules.none { it.key == key }) return null
        val request = SettingChangeRequest(getSettingKey(key), enabled, ValueType.BOOLEAN)
        val existing = settingsService.findByKey(request.key)
        if (existing == null) settingsService.create(request) else settingsService.update(existing.id, request)
        logger.info("[$key] module enabled: $enabled")
        return ModuleInfo(key, enabled)
    }

    fun getDisabledActivitySources(): Set<String> {
        return getDisabled().flatMap { it.activitySources }.toSet()
    }

    fun isNotificationEnabled(type: String): Boolean {
        return getDisabled().none { type.substringBefore('.') in it.notificationSources }
    }

    private fun getDisabled() = modules.filter { !isEnabled(it.key) }

    private fun getSettingKey(key: String) = "module.$key.enabled"
}
