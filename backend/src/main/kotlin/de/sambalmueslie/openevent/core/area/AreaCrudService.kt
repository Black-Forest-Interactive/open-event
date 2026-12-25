package de.sambalmueslie.openevent.core.area

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.area.api.Area
import de.sambalmueslie.openevent.core.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.area.db.AreaStorage
import de.sambalmueslie.openevent.core.group.db.GroupStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class AreaCrudService(
    storage: AreaStorage,
    private val groupStorage: GroupStorage,
) : BaseCrudService<Long, Area, AreaChangeRequest, AreaChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(AreaCrudService::class.java)
    }

    override fun delete(actor: Account, id: Long): Area? {
        if (groupStorage.existsByArea(id)) throw InvalidRequestException("Area $id is still used by a group")
        return super.delete(actor, id)
    }

    override fun isValid(request: AreaChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.lat !in -90.0..90.0) throw InvalidRequestException("Latitude must be between -90 and 90")
        if (request.lon !in -180.0..180.0) throw InvalidRequestException("Longitude must be between -180 and 180")
        if (request.radius <= 0) throw InvalidRequestException("Radius must be greater than zero")
    }
}
