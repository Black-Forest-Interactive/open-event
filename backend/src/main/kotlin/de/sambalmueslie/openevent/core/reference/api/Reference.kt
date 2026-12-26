package de.sambalmueslie.openevent.core.reference.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Reference(
    override val id: Long,
    val title: String,
    val url: String,
) : BusinessObject<Long>
