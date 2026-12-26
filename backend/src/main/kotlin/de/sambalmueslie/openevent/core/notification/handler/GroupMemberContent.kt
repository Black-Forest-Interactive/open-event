package de.sambalmueslie.openevent.core.notification.handler

import de.sambalmueslie.openevent.core.group.api.Group

data class GroupMemberContent(val group: Group, val name: String, val note: String)
