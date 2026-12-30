package de.sambalmueslie.openevent.gateway.backoffice.account

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import de.sambalmueslie.openevent.infrastructure.keycloak.KeycloakService
import de.sambalmueslie.openevent.infrastructure.keycloak.api.KeycloakUser
import de.sambalmueslie.openevent.infrastructure.keycloak.api.KeycloakUserChangeRequest
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class AccountIdpGuardService(
    private val service: KeycloakService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "account.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Account IDP API")

    fun get(auth: Authentication, id: Long): AccountIdpInfo? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = accountService.get(id) ?: return@checkPermission null
            if (account.serviceAccount || !service.isEnabled()) return@checkPermission AccountIdpInfo(false)
            AccountIdpInfo(true, isOwn(auth, id), account.externalId?.let { service.getUser(it) })
        }

    fun update(auth: Authentication, id: Long, request: KeycloakUserChangeRequest) =
        change(auth, id, AuditAction.ACCOUNT_IDP_CHANGED) { externalId ->
            service.updateUser(externalId, request)?.also { accountService.rename(accountService.find(auth), id, it.firstName, it.lastName) }
        }

    fun setGroups(auth: Authentication, id: Long, groupIds: Set<String>) =
        auth.checkPermission(PERMISSION_ADMIN) {
            if (isOwn(auth, id)) throw InvalidRequestException("Own groups cannot be changed")
            change(auth, id, AuditAction.ACCOUNT_IDP_GROUPS_CHANGED) { service.setGroups(it, groupIds) }
        }

    fun syncEnabled(auth: Authentication, id: Long) =
        change(auth, id, AuditAction.ACCOUNT_IDP_CHANGED) { service.setEnabled(it, accountService.get(id)?.status != AccountStatus.DISABLED) }

    fun sendVerification(auth: Authentication, id: Long) = execute(auth, id, AuditAction.ACCOUNT_IDP_MAIL_SENT) { service.sendVerification(it) }

    fun sendPasswordReset(auth: Authentication, id: Long) = execute(auth, id, AuditAction.ACCOUNT_IDP_MAIL_SENT) { service.sendPasswordReset(it) }

    fun logout(auth: Authentication, id: Long) = execute(auth, id, AuditAction.ACCOUNT_IDP_LOGGED_OUT) { service.logout(it) }

    private fun change(auth: Authentication, id: Long, action: AuditAction, function: (String) -> KeycloakUser?): AccountIdpInfo? =
        execute(auth, id, action, function)?.let { AccountIdpInfo(true, isOwn(auth, id), it) }

    private fun <T : Any> execute(auth: Authentication, id: Long, action: AuditAction, function: (String) -> T?): T? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = accountService.get(id)?.takeUnless { it.serviceAccount } ?: return@checkPermission null
            val externalId = account.externalId ?: throw InvalidRequestException("Account has no login")
            logger.traceAction(auth, action, id.toString()) { function(externalId) }
        }

    private fun isOwn(auth: Authentication, id: Long) = accountService.find(auth).id == id
}
