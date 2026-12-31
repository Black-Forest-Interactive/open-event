package de.sambalmueslie.openevent.core.base.address.db

import de.sambalmueslie.openevent.common.SimpleDataObject
import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.base.address.api.AddressChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Address")
@Table(name = "address")
data class AddressData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,
    @Column var street: String,
    @Column var streetNumber: String,
    @Column var zip: String,
    @Column var city: String,
    @Column var country: String,
    @Column var additionalInfo: String,
    @Column var standard: Boolean,

    @Column var lat: Double,
    @Column var lon: Double,

    @Column var accountId: Long,
    @Column var name: String,

    @Column var created: LocalDateTime = LocalDateTime.now(),
    @Column var updated: LocalDateTime? = null
) : SimpleDataObject<Address> {

    companion object {
        fun create(
            account: Account,
            request: AddressChangeRequest,
            standard: Boolean,
            timestamp: LocalDateTime
        ): AddressData {
            return AddressData(
                0,
                request.street,
                request.streetNumber,
                request.zip,
                request.city,
                request.country,
                request.additionalInfo,
                standard,
                request.lat,
                request.lon,
                account.id,
                request.name.trim(),
                timestamp
            )
        }
    }

    override fun convert(): Address {
        return Address(id, street, streetNumber, zip, city, country, additionalInfo, standard, lat, lon, name)
    }

    fun update(request: AddressChangeRequest, timestamp: LocalDateTime): AddressData {
        street = request.street
        streetNumber = request.streetNumber
        zip = request.zip
        city = request.city
        country = request.country
        additionalInfo = request.additionalInfo
        lat = request.lat
        lon = request.lon
        name = request.name.trim()
        updated = timestamp
        return this
    }

    fun setDefault(standard: Boolean, timestamp: LocalDateTime): AddressData {
        this.standard = standard
        updated = timestamp
        return this
    }
}
