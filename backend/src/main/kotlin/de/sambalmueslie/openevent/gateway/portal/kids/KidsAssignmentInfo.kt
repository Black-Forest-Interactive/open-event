package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class KidsAssignmentInfo(
    val id: Long,
    val responsibility: Responsibility?,
    val account: AccountInfo?,
    val name: String,
    val amount: Int,
    val declined: Boolean,
    val notified: Boolean,
    val absent: Boolean,
)
