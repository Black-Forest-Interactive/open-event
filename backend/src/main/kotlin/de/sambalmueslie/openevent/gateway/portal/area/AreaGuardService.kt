package de.sambalmueslie.openevent.gateway.portal.area

import de.sambalmueslie.openevent.core.area.AreaCrudService
import de.sambalmueslie.openevent.core.checkPermission
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class AreaGuardService(private val service: AreaCrudService) {
    companion object {
        private const val PERMISSION_READ = "group.read"
    }

    fun get(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_READ) { service.get(id) }

    fun getAll(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_READ) { service.getAll(pageable) }
}
