package de.sambalmueslie.openevent.core.base.permission.api

import de.sambalmueslie.openevent.common.BusinessObject

data class PermissionSet(
    override val id: Long,
    val name: String,
    val description: String,
    val roles: Set<String>,
) : BusinessObject<Long>
