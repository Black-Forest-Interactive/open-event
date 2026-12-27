package de.sambalmueslie.openevent.core.module.venue.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.venue.api.Venue
import de.sambalmueslie.openevent.core.module.venue.api.VenueChangeRequest
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Venue")
@Table(name = "venue")
data class VenueData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var name: String,
    @Column var description: String,

    @Column var street: String,
    @Column var streetNumber: String,
    @Column var zip: String,
    @Column var city: String,
    @Column var country: String,
    @Column var additionalInfo: String,
    @Column var lat: Double,
    @Column var lon: Double,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: VenueChangeRequest, timestamp: LocalDateTime): VenueData {
            return VenueData(
                0,
                request.name,
                request.description,
                request.street,
                request.streetNumber,
                request.zip,
                request.city,
                request.country,
                request.additionalInfo,
                request.lat,
                request.lon,
                timestamp
            )
        }
    }

    fun convert(): Venue {
        return Venue(id, name, description, street, streetNumber, zip, city, country, additionalInfo, lat, lon)
    }

    fun update(request: VenueChangeRequest, timestamp: LocalDateTime): VenueData {
        name = request.name
        description = request.description
        street = request.street
        streetNumber = request.streetNumber
        zip = request.zip
        city = request.city
        country = request.country
        additionalInfo = request.additionalInfo
        lat = request.lat
        lon = request.lon
        updated = timestamp
        return this
    }
}
