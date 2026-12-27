package de.sambalmueslie.openevent.core.module.venue

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.module.venue.api.Venue
import de.sambalmueslie.openevent.core.module.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.venue.db.VenueStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class VenueCrudService(
    storage: VenueStorage
) : BaseCrudService<Long, Venue, VenueChangeRequest, VenueChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(VenueCrudService::class.java)
    }

    override fun isValid(request: VenueChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.street.isBlank()) throw InvalidRequestException("Street cannot be blank")
        if (request.zip.isBlank()) throw InvalidRequestException("Zip cannot be blank")
        if (request.city.isBlank()) throw InvalidRequestException("City cannot be blank")
    }
}
