package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.mail.GroupMailService
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailOption
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailRequest
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailResult
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class GroupMailGuardService(
    private val service: GroupMailService,
    private val groupService: GroupCrudService,
    private val accessService: GroupAccessService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_READ = "group.read"
    }

    private val logger = audit.getLogger("APP Group Mail API")

    fun getOptions(auth: Authentication, id: Long, appointmentId: Long?): List<GroupMailOption>? {
        val (group, account) = getAllowed(auth, id) ?: return null
        return service.getOptions(account, group, appointmentId)
    }

    fun send(auth: Authentication, id: Long, request: GroupMailRequest): GroupMailResult? {
        val (group, account) = getAllowed(auth, id) ?: return null
        return logger.traceAction(auth, AuditAction.GROUP_MAIL_SENT, id.toString(), request.copy(message = "", attachments = emptyList())) { service.send(account, group, request) }
    }

    private fun getAllowed(auth: Authentication, id: Long): Pair<Group, Account>? {
        val group = groupService.get(id) ?: return null
        val account = accountService.find(auth)
        if (!accessService.isReadable(account, group, PERMISSION_READ in auth.getRealmRoles())) return null
        if (!accessService.canMail(account, group)) throw IllegalAccessException("You are not allowed to send mails to group $id")
        return Pair(group, account)
    }
}
