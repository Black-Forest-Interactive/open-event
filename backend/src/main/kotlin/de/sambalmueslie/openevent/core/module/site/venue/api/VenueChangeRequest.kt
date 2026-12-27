package de.sambalmueslie.openevent.core.module.site.venue.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class VenueChangeRequest(
    val name: String,
    val description: String,
    val status: VenueStatus,
) : BusinessObjectChangeRequest
