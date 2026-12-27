package de.sambalmueslie.openevent.core.module.venue.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Venue(
    override val id: Long,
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
) : BusinessObject<Long>