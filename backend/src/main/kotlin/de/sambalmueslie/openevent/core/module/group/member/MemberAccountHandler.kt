package de.sambalmueslie.openevent.core.module.group.member

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import io.micronaut.context.annotation.Context

@Context
class MemberAccountHandler(
    memberService: MemberCrudService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
    private val moduleService: ModuleService,
) : MemberChangeListener {

    init {
        memberService.register(this)
    }

    override fun handleAdded(actor: Account, group: Group, member: Member) = confirm(actor, group, member)

    override fun handleConfirmed(actor: Account, group: Group, member: Member) = confirm(actor, group, member)

    private fun confirm(actor: Account, group: Group, member: Member) {
        if (!moduleService.isEnabled(SiteModule.KEY) || groupService.getSite(group) == null) return
        if (accountService.get(actor.id)?.status != AccountStatus.CONFIRMED) return
        accountService.confirm(actor, member.accountId)
    }
}
