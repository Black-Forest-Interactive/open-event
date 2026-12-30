package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.member.MemberChangeListener
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.context.annotation.Context

@Context
class KidsMemberHandler(
    memberService: MemberCrudService,
    private val groupService: GroupCrudService,
    private val kidsGroupService: KidsGroupService,
    private val assignmentService: KidsAssignmentService,
) : MemberChangeListener {

    init {
        memberService.register(this)
    }

    override fun handleUpdated(actor: Account, obj: Member) {
        if (obj.status != MemberStatus.ACTIVE) remove(obj)
    }

    override fun handleDeleted(actor: Account, obj: Member) = remove(obj)

    private fun remove(member: Member) {
        val kidsGroup = groupService.get(member.groupId)?.let { kidsGroupService.get(it) } ?: return
        assignmentService.removeMember(kidsGroup, member)
    }
}
