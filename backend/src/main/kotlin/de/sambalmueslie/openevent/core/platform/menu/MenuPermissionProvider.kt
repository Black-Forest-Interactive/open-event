package de.sambalmueslie.openevent.core.platform.menu

import de.sambalmueslie.openevent.core.platform.account.api.Account

interface MenuPermissionProvider {
    fun getPermissions(account: Account): Set<String>
}
