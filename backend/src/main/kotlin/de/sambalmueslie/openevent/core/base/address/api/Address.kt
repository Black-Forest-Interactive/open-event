package de.sambalmueslie.openevent.core.base.address.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Address(
    override val id: Long,

    val street: String,
    val streetNumber: String,
    val zip: String,
    val city: String,
    val country: String,
    val additionalInfo: String,
    val standard: Boolean,

    val lat: Double,
    val lon: Double,
    val name: String = "",
) : BusinessObject<Long> {
    fun format(): String {
        return "$street $streetNumber, $zip $city"
    }
}
