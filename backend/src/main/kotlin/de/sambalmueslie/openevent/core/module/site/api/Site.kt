package de.sambalmueslie.openevent.core.module.site.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Site(
    override val id: Long,
    val name: String,
    val description: String,
    val status: SiteStatus,
    val imageUrl: String,
    val addressId: Long,
) : BusinessObject<Long>
