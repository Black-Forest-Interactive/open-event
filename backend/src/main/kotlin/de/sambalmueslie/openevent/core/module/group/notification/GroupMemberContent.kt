package de.sambalmueslie.openevent.core.module.group.notification

import de.sambalmueslie.openevent.core.module.group.api.Group

data class GroupMemberContent(val group: Group, val name: String, val note: String, val link: String = "")
