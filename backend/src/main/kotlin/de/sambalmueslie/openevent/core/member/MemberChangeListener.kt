package de.sambalmueslie.openevent.core.member

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.member.api.Member

interface MemberChangeListener : BusinessObjectChangeListener<Long, Member> {
}