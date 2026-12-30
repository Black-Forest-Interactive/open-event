package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.platform.account.api.Account

data class KidsLink(
    val account: Account,
    val group: Group,
    val kidsGroup: KidsGroup,
)
