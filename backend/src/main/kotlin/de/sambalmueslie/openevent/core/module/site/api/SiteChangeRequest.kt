package de.sambalmueslie.openevent.core.module.site.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import de.sambalmueslie.openevent.core.base.address.api.AddressChangeRequest

data class SiteChangeRequest(
    val name: String,
    val description: String,
    val status: SiteStatus,
    val imageUrl: String,
    val address: AddressChangeRequest,
) : BusinessObjectChangeRequest
