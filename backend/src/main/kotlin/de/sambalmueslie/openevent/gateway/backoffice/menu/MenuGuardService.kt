package de.sambalmueslie.openevent.gateway.backoffice.menu

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.platform.menu.MenuLayoutService
import de.sambalmueslie.openevent.core.platform.menu.MenuService
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import de.sambalmueslie.openevent.core.platform.menu.api.MenuLayoutChangeRequest
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class MenuGuardService(
    private val service: MenuService,
    private val layoutService: MenuLayoutService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "settings.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Menu API")

    fun get(auth: Authentication) = service.getMenu(MenuApp.BACKOFFICE, auth.getRealmRoles())

    fun getLayout(auth: Authentication, app: MenuApp) = auth.checkPermission(PERMISSION_ADMIN) { layoutService.getLayout(app) }

    fun updateLayout(auth: Authentication, app: MenuApp, request: MenuLayoutChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceAction(auth, AuditAction.MENU_LAYOUT_CHANGED, app.name, request) { layoutService.update(app, request) }
        }

    fun resetLayout(auth: Authentication, app: MenuApp) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceAction(auth, AuditAction.MENU_LAYOUT_RESET, app.name) { layoutService.reset(app) }
        }
}
