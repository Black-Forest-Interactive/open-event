package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility

data class GroupTaskInfo(
    val responsibility: Responsibility,
    val needed: Int,
)
