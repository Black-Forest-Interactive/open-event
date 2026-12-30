package de.sambalmueslie.openevent.core.module.group.member

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface MemberChangeListener : BusinessObjectChangeListener<Long, Member> {
    fun handleRequested(actor: Account, group: Group, member: Member) {
        // intentionally left empty
    }

    fun handleConfirmed(actor: Account, group: Group, member: Member) {
        // intentionally left empty
    }

    fun handleAdded(actor: Account, group: Group, member: Member) {}

    fun handleRejected(actor: Account, group: Group, member: Member) {
        // intentionally left empty
    }
}
