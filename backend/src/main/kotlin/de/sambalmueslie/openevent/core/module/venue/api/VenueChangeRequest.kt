package de.sambalmueslie.openevent.core.module.venue.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class VenueChangeRequest(
    val name: String,
    val description: String,

    val street: String,
    val streetNumber: String,
    val zip: String,
    val city: String,
    val country: String,
    val additionalInfo: String,

    val lat: Double,
    val lon: Double,
) : BusinessObjectChangeRequest
