package de.sambalmueslie.openevent.core.module.site.venue.layout.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class VenueLayoutCopyRequest(
    val name: String,
) : BusinessObjectChangeRequest
