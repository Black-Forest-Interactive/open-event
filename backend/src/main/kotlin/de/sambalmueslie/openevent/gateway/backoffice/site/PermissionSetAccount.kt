package de.sambalmueslie.openevent.gateway.backoffice.site

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class PermissionSetAccount(
    val account: AccountInfo,
    val groups: List<Group>,
)
