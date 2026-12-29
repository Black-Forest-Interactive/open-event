package de.sambalmueslie.openevent.core.module.group.appointment

import de.sambalmueslie.openevent.core.module.group.member.MemberChangeListener
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.context.annotation.Context

@Context
class GroupAppointmentMemberHandler(
    memberService: MemberCrudService,
    private val service: GroupAppointmentService,
) : MemberChangeListener {

    init {
        memberService.register(this)
    }

    override fun handleCreated(actor: Account, obj: Member) = service.updateMember(actor, obj)

    override fun handleUpdated(actor: Account, obj: Member) = service.updateMember(actor, obj)

    override fun handleDeleted(actor: Account, obj: Member) = service.removeMember(obj)
}
