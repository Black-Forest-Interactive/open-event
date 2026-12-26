package de.sambalmueslie.openevent.core.responsibility.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Responsibility(
    override val id: Long,
    val name: String,
) : BusinessObject<Long>
