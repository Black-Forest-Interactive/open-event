package de.sambalmueslie.openevent.core.member

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.member.api.Member

interface MemberChangeListener : BusinessObjectChangeListener<Long, Member> {
    fun handleRequested(actor: Account, group: Group, member: Member) {
        // intentionally left empty
    }

    fun handleConfirmed(actor: Account, group: Group, member: Member) {
        // intentionally left empty
    }

    fun handleRejected(actor: Account, group: Group, member: Member) {
        // intentionally left empty
    }
}
