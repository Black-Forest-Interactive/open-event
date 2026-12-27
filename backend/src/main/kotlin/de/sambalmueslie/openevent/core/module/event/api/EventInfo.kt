package de.sambalmueslie.openevent.core.module.event.api

import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationInfo
import de.sambalmueslie.openevent.core.module.event.share.api.ShareInfo

data class EventInfo(
    val event: Event,
    val location: Location?,
    val registration: RegistrationInfo?,
    val audiences: List<Audience>,
    val categories: List<Category>,
    val share: ShareInfo?,
    val bookmarked: Boolean,
    val canEdit: Boolean,
    /** whether a banner image was uploaded; clients only request the banner if so */
    val hasBanner: Boolean = false,
)