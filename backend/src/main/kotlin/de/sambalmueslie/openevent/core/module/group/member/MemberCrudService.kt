package de.sambalmueslie.openevent.core.module.group.member

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupPermissionService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberSharingRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class MemberCrudService(
    private val storage: MemberStorage,
    private val addressService: AddressCrudService,
    private val responsibilityService: ResponsibilityCrudService,
    private val permissionService: GroupPermissionService,
    private val accessService: GroupAccessService,
) : BaseCrudService<Long, Member, MemberChangeRequest, MemberChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(MemberCrudService::class.java)
        private val MODERATOR_ROLES = setOf(MemberRole.LEADER, MemberRole.HOST)
        private const val MAX_NOTE_LENGTH = 1000
    }

    fun get(group: Group): List<Member> {
        return storage.get(group)
    }

    fun getByAccount(account: Account): List<Member> {
        return storage.getByAccount(account)
    }

    fun findByAccount(group: Group, account: Account): Member? {
        return storage.findByAccount(group, account)
    }

    fun create(actor: Account, group: Group, account: Account, request: MemberChangeRequest): Member {
        isValid(request)
        validateAddress(account.id, request.addressId)
        val result = permissionService.syncAfter(setOf(account.id)) { storage.create(request, account, group) }
        notifyCreated(actor, result)
        return result
    }

    override fun update(actor: Account, id: Long, request: MemberChangeRequest): Member {
        val member = storage.get(id) ?: throw InvalidRequestException("Cannot find member $id")
        if (request.addressId != member.addressId) validateAddress(member.accountId, request.addressId)
        isValid(request)
        val result = permissionService.syncAfter(setOf(member.accountId)) { storage.update(id, request) }
        notifyUpdated(actor, result)
        return result
    }

    override fun delete(actor: Account, id: Long): Member? {
        val member = storage.get(id) ?: return null
        val result = permissionService.syncAfter(setOf(member.accountId)) { storage.delete(id) } ?: return null
        notifyDeleted(actor, result)
        return result
    }

    fun request(actor: Account, group: Group, request: MemberJoinRequest): Member {
        val changeRequest = MemberChangeRequest(
            MemberRole.MEMBER,
            MemberStatus.REQUESTED,
            request.note,
            request.sharePhone,
            request.shareEmail,
            request.addressId,
            request.shareBirthday
        )
        val existing = storage.findByAccount(group, actor)
            ?: return create(actor, group, actor, changeRequest).also { notifyRequested(actor, group, it) }
        return when (existing.status) {
            MemberStatus.ACTIVE -> existing
            MemberStatus.REQUESTED -> update(actor, existing.id, changeRequest.copy(role = existing.role))
            MemberStatus.INACTIVE -> update(actor, existing.id, changeRequest).also { notifyRequested(actor, group, it) }
        }
    }

    fun join(actor: Account, group: Group): Member = activate(actor, group, actor)

    fun add(actor: Account, group: Group, account: Account): Member {
        if (storage.findByAccount(group, account)?.status == MemberStatus.ACTIVE) throw InvalidRequestException("Account ${account.id} is already member of group ${group.id}")
        if (account.serviceAccount || account.status == AccountStatus.DISABLED) throw InvalidRequestException("Account ${account.id} cannot be added")
        return activate(actor, group, account).also { member -> notify { it.handleAdded(actor, group, member) } }
    }

    fun remove(actor: Account, group: Group, memberId: Long, unrestricted: Boolean = false): Member? {
        val member = getActive(group, memberId)
        if (isLastLeader(group, member)) throw InvalidRequestException("The last leader of group ${group.id} cannot be removed")
        if (!unrestricted && member.role != MemberRole.MEMBER && !isActive(group, actor, setOf(MemberRole.LEADER)) && !accessService.canManageMembers(actor, group)) {
            throw IllegalAccessException("Only an active leader can remove a leader or host")
        }
        return delete(actor, member.id)
    }

    private fun activate(actor: Account, group: Group, account: Account): Member {
        val members = storage.get(group)
        val existing = members.find { it.accountId == account.id }
        if (existing?.status == MemberStatus.ACTIVE) return existing
        if (group.calculateFreeSeats(members.count { it.status == MemberStatus.ACTIVE }) == 0) throw InvalidRequestException("Group ${group.id} is full")
        if (existing == null) return create(actor, group, account, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
        return update(actor, existing.id, toChangeRequest(existing).copy(role = MemberRole.MEMBER, status = MemberStatus.ACTIVE))
    }

    private fun notifyRequested(actor: Account, group: Group, member: Member) {
        notify { it.handleRequested(actor, group, member) }
    }

    fun confirm(actor: Account, group: Group, memberId: Long): Member {
        val member = getRequested(actor, group, memberId)
        val result = update(actor, member.id, toChangeRequest(member).copy(status = MemberStatus.ACTIVE))
        notify { it.handleConfirmed(actor, group, result) }
        return result
    }

    fun reject(actor: Account, group: Group, memberId: Long): Member? {
        val member = getRequested(actor, group, memberId)
        val result = delete(actor, member.id) ?: return null
        notify { it.handleRejected(actor, group, result) }
        return result
    }

    fun updateRole(actor: Account, group: Group, memberId: Long, role: MemberRole, unrestricted: Boolean = false): Member {
        if (!unrestricted && !isActive(group, actor, setOf(MemberRole.LEADER)) && !accessService.canManageMembers(actor, group)) throw IllegalAccessException("Only an active leader can change roles")
        val member = getActive(group, memberId)
        if (member.role == role) return member
        if (isLastLeader(group, member)) throw InvalidRequestException("The last leader of group ${group.id} cannot change the role")
        return update(actor, member.id, toChangeRequest(member).copy(role = role))
    }

    fun setResponsibilities(actor: Account, group: Group, memberId: Long, responsibilityIds: Set<Long>): Member {
        if (!isActive(group, actor, MODERATOR_ROLES)) throw IllegalAccessException("Only an active leader or host can assign responsibilities")
        val member = getActive(group, memberId)
        val responsibilities = responsibilityService.getByIds(responsibilityIds)
        if (responsibilities.size != responsibilityIds.size) throw InvalidRequestException("Cannot find all responsibilities")
        storage.setResponsibilities(member, responsibilities)
        notifyUpdated(actor, member)
        return member
    }

    fun getResponsibilities(members: List<Member>): Map<Long, List<Responsibility>> {
        return storage.getResponsibilities(members)
    }

    fun isLastLeader(group: Group, member: Member): Boolean {
        if (!isActiveLeader(member)) return false
        return storage.get(group).none { it.id != member.id && isActiveLeader(it) }
    }

    private fun isActiveLeader(member: Member) = member.status == MemberStatus.ACTIVE && member.role == MemberRole.LEADER

    private fun isActive(group: Group, account: Account, roles: Set<MemberRole>): Boolean {
        val member = storage.findByAccount(group, account) ?: return false
        return member.status == MemberStatus.ACTIVE && member.role in roles
    }

    private fun getActive(group: Group, memberId: Long): Member {
        return storage.get(group).find { it.id == memberId && it.status == MemberStatus.ACTIVE }
            ?: throw InvalidRequestException("Cannot find active member $memberId in group ${group.id}")
    }

    fun updateSharing(actor: Account, group: Group, request: MemberSharingRequest): Member {
        val member = getOwn(actor, group)
        val changeRequest = toChangeRequest(member).copy(sharePhone = request.sharePhone, shareEmail = request.shareEmail, shareBirthday = request.shareBirthday)
        return update(actor, member.id, changeRequest)
    }

    fun updateAddress(actor: Account, group: Group, addressId: Long?): Member {
        val member = getOwn(actor, group)
        return update(actor, member.id, toChangeRequest(member).copy(addressId = addressId))
    }

    fun deleteByGroup(actor: Account, group: Group) {
        storage.get(group).forEach { delete(actor, it.id) }
    }

    private fun getOwn(actor: Account, group: Group): Member {
        return storage.findByAccount(group, actor)
            ?: throw InvalidRequestException("Account ${actor.id} is not member of group ${group.id}")
    }

    private fun toChangeRequest(member: Member) = MemberChangeRequest(
        member.role,
        member.status,
        member.note,
        member.sharePhone,
        member.shareEmail,
        member.addressId,
        member.shareBirthday
    )

    private fun validateAddress(accountId: Long, addressId: Long?) {
        if (addressId == null) return
        if (addressService.getData(addressId)?.accountId != accountId) {
            throw InvalidRequestException("Cannot find address $addressId for account $accountId")
        }
    }

    private fun getRequested(actor: Account, group: Group, memberId: Long): Member {
        if (!isActive(group, actor, MODERATOR_ROLES) && !accessService.canManageMembers(actor, group)) {
            throw IllegalAccessException("Only an active leader or host can decide about member requests")
        }
        val member = storage.get(group).find { it.id == memberId }
            ?: throw InvalidRequestException("Cannot find member $memberId in group ${group.id}")
        if (member.status != MemberStatus.REQUESTED) throw InvalidRequestException("Member $memberId has no open request")
        return member
    }

    override fun isValid(request: MemberChangeRequest) {
        if (request.note.length > MAX_NOTE_LENGTH) throw InvalidRequestException("Note is too long")
    }
}
