package de.sambalmueslie.openevent.core.module.group.invitation

import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.invitation.api.GroupInvitation
import de.sambalmueslie.openevent.core.module.group.invitation.db.GroupInvitationData
import de.sambalmueslie.openevent.core.module.group.invitation.db.GroupInvitationRepository
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import java.util.*

@Singleton
class GroupInvitationService(
    private val repository: GroupInvitationRepository,
    private val groupService: GroupCrudService,
    private val accessService: GroupAccessService,
    private val accountService: AccountCrudService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val VALID_DAYS = 14L
    }

    fun create(actor: Account, group: Group): GroupInvitation {
        val now = timeProvider.now()
        val data = GroupInvitationData(group.id, UUID.randomUUID().toString(), actor.id, now, now.plusDays(VALID_DAYS))
        val result = if (repository.findByGroupId(group.id) == null) repository.save(data) else repository.update(data)
        return result.convert()
    }

    fun get(group: Group): GroupInvitation? {
        return repository.findByGroupId(group.id)?.convert()?.takeIf { isValid(it, group) }
    }

    fun find(token: String): Pair<GroupInvitation, Group>? {
        val invitation = repository.findByToken(token)?.convert() ?: return null
        val group = groupService.get(invitation.groupId) ?: return null
        return if (isValid(invitation, group)) Pair(invitation, group) else null
    }

    fun revoke(group: Group) {
        repository.deleteByGroupId(group.id)
    }

    private fun isValid(invitation: GroupInvitation, group: Group): Boolean {
        if (group.status != GroupStatus.ACTIVE || !invitation.expires.isAfter(timeProvider.now())) return false
        val creator = accountService.getById(invitation.accountId) ?: return false
        return accessService.canInvite(creator, group)
    }
}
