package de.sambalmueslie.openevent.gateway.backoffice.newsletter

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.notification.NewsletterNotificationHandler
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.PreferencesCrudService
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.notification.NotificationSettingCrudService
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class NewsletterGuardService(
    private val settingService: NotificationSettingCrudService,
    private val preferencesService: PreferencesCrudService,
    private val accountService: AccountCrudService,
) {
    companion object {
        private const val PERMISSION_READ = "mail.read"
        private const val PERMISSION_WRITE = "mail.write"
        private const val PERMISSION_ADMIN = "mail.admin"
    }

    fun getSubscribers(auth: Authentication, pageable: Pageable): Page<AccountInfo> =
        auth.checkPermission(PERMISSION_ADMIN) {
            val prefs = preferencesService.findByEmailNotificationsEnabled(pageable)
            val infos = prefs.content.mapNotNull { pref ->
                val acc = accountService.getById(pref.id) ?: return@mapNotNull null
                accountService.getInfo(acc)
            }
            Page.of(infos, prefs.pageable, prefs.totalSize)
        }

    fun getSetting(auth: Authentication) =
        auth.checkPermission(PERMISSION_READ, PERMISSION_ADMIN) { settingService.findByName(NewsletterNotificationHandler.SETTING_NAME) }

    fun setSettingEnabled(auth: Authentication, id: Long, value: PatchRequest<Boolean>) =
        auth.checkPermission(PERMISSION_WRITE, PERMISSION_ADMIN) { settingService.setEnabled(id, value) }
}
