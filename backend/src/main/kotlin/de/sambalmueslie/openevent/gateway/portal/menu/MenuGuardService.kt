package de.sambalmueslie.openevent.gateway.portal.menu

import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.platform.menu.MenuService
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class MenuGuardService(private val service: MenuService) {

    fun get(auth: Authentication) = service.getMenu(MenuApp.PORTAL, auth.getRealmRoles())
}
