package de.sambalmueslie.openevent.core.base.permission.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class PermissionSetChangeRequest(
    val name: String,
    val description: String,
    val roles: Set<String>,
) : BusinessObjectChangeRequest
