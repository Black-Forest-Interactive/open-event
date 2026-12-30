package de.sambalmueslie.openevent.core.module.event.location.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Location(
    override val id: Long,

    val eventId: Long,

    val street: String,
    val streetNumber: String,
    val zip: String,
    val city: String,
    val country: String,
    val additionalInfo: String,

    val lat: Double,
    val lon: Double,

    val size: Int,
    val publicAddress: Boolean = false,
    val addressHidden: Boolean = false,

) : BusinessObject<Long> {
    fun format(): String {
        return listOf("$street $streetNumber", "$zip $city").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
    }

    fun hideAddress() = copy(street = "", streetNumber = "", additionalInfo = "", lat = 0.0, lon = 0.0, addressHidden = true)
}
