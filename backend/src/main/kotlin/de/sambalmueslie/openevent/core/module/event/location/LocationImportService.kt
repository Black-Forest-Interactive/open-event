package de.sambalmueslie.openevent.core.module.event.location

import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.base.address.api.AddressChangeRequest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton

@Singleton
class LocationImportService(
    private val eventService: EventCrudService,
    private val locationService: LocationCrudService,
    private val addressService: AddressCrudService,
) {

    fun importLocations(account: Account): Page<Address> {
        PageableSequence { eventService.getOwned(account, it) }
            .mapNotNull {
                val l = locationService.findByEvent(it) ?: return@mapNotNull null
                AddressChangeRequest(
                    l.street,
                    l.streetNumber,
                    l.zip,
                    l.city,
                    l.country,
                    l.additionalInfo,
                    l.lat,
                    l.lon
                )
            }
            .distinctBy { "${it.street.trim()}${it.streetNumber.trim()}${it.zip.trim()}${it.city.trim()}${it.country.trim()}${it.additionalInfo.trim()}" }
            .forEach { addressService.create(account, account, it) }

        return addressService.getAllForAccount(account, Pageable.from(0, 20))
    }
}
