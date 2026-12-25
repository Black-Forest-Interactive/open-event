package de.sambalmueslie.openevent.core.member

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.address.AddressCrudService
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.member.api.Member
import de.sambalmueslie.openevent.core.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.member.api.MemberRole
import de.sambalmueslie.openevent.core.member.api.MemberSharingRequest
import de.sambalmueslie.openevent.core.member.api.MemberStatus
import de.sambalmueslie.openevent.core.member.db.MemberStorage
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class MemberCrudService(
    private val storage: MemberStorage,
    private val addressService: AddressCrudService,
) : BaseCrudService<Long, Member, MemberChangeRequest, MemberChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(MemberCrudService::class.java)
        private val MODERATOR_ROLES = setOf(MemberRole.LEADER, MemberRole.HOST)
        private const val MAX_NOTE_LENGTH = 1000
    }

    fun get(group: Group): List<Member> {
        return storage.get(group)
    }

    fun findByAccount(group: Group, account: Account): Member? {
        return storage.findByAccount(group, account)
    }

    fun create(actor: Account, group: Group, account: Account, request: MemberChangeRequest): Member {
        isValid(request)
        validateAddress(account.id, request.addressId)
        val result = storage.create(request, account, group)
        notifyCreated(actor, result)
        return result
    }

    override fun update(actor: Account, id: Long, request: MemberChangeRequest): Member {
        val member = storage.get(id) ?: throw InvalidRequestException("Cannot find member $id")
        if (request.addressId != member.addressId) validateAddress(member.accountId, request.addressId)
        return super.update(actor, id, request)
    }

    fun request(actor: Account, group: Group, request: MemberJoinRequest): Member {
        val changeRequest = MemberChangeRequest(
            MemberRole.MEMBER,
            MemberStatus.REQUESTED,
            request.note,
            request.sharePhone,
            request.shareEmail,
            request.addressId
        )
        val existing = storage.findByAccount(group, actor) ?: return create(actor, group, actor, changeRequest)
        return when (existing.status) {
            MemberStatus.ACTIVE -> existing
            MemberStatus.REQUESTED -> update(actor, existing.id, changeRequest.copy(role = existing.role))
            MemberStatus.INACTIVE -> update(actor, existing.id, changeRequest)
        }
    }

    fun confirm(actor: Account, group: Group, memberId: Long): Member {
        val member = getRequested(actor, group, memberId)
        return update(actor, member.id, toChangeRequest(member).copy(status = MemberStatus.ACTIVE))
    }

    fun reject(actor: Account, group: Group, memberId: Long): Member? {
        val member = getRequested(actor, group, memberId)
        return delete(actor, member.id)
    }

    fun updateSharing(actor: Account, group: Group, request: MemberSharingRequest): Member {
        val member = getOwn(actor, group)
        val changeRequest = toChangeRequest(member).copy(sharePhone = request.sharePhone, shareEmail = request.shareEmail)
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
        member.addressId
    )

    private fun validateAddress(accountId: Long, addressId: Long?) {
        if (addressId == null) return
        if (addressService.getData(addressId)?.accountId != accountId) {
            throw InvalidRequestException("Cannot find address $addressId for account $accountId")
        }
    }

    private fun getRequested(actor: Account, group: Group, memberId: Long): Member {
        val moderator = storage.findByAccount(group, actor)
        if (moderator == null || moderator.status != MemberStatus.ACTIVE || moderator.role !in MODERATOR_ROLES) {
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
