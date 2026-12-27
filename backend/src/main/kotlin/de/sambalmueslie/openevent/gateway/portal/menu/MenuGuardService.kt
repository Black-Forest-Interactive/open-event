package de.sambalmueslie.openevent.gateway.portal.menu

import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import de.sambalmueslie.openevent.core.platform.menu.MenuService
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class MenuGuardService(
    private val service: MenuService,
    private val accountService: AccountCrudService,
    private val permissionProviders: List<MenuPermissionProvider>,
) {

    fun get(auth: Authentication) = service.getMenu(MenuApp.PORTAL, auth.getRealmRoles() + getPermissions(auth))

    private fun getPermissions(auth: Authentication): Set<String> {
        val account = accountService.get(auth) ?: return emptySet()
        return permissionProviders.flatMap { it.getPermissions(account) }.toSet()
    }
}
