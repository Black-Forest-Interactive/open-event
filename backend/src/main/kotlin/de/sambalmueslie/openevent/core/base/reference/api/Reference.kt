package de.sambalmueslie.openevent.core.base.reference.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Reference(
    override val id: Long,
    val title: String,
    val url: String,
    val section: String,
    val description: String,
) : BusinessObject<Long>
