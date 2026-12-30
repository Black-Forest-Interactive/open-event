package de.sambalmueslie.openevent.core.module.event.location.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class LocationChangeRequest(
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
) : BusinessObjectChangeRequest
