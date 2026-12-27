package de.sambalmueslie.openevent.gateway.backoffice.module

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class ModuleGuardService(
    private val service: ModuleService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "settings.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Module API")

    fun getAll(auth: Authentication) = auth.checkPermission(PERMISSION_ADMIN) { service.getAll() }

    fun setEnabled(auth: Authentication, key: String, value: PatchRequest<Boolean>) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceAction(auth, AuditAction.MODULE_ENABLED_CHANGED, key, value) { service.setEnabled(key, value.value) }
        }
}
