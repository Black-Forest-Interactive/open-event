package de.sambalmueslie.openevent.core.module.site.venue.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Venue(
    override val id: Long,
    val roomId: Long,
    val name: String,
    val description: String,
    val status: VenueStatus,
) : BusinessObject<Long>
