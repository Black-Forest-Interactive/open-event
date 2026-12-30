package de.sambalmueslie.openevent.core.module.worship.kids.notification

import de.sambalmueslie.openevent.core.module.group.api.Group

data class KidsAssignmentContent(
    val group: Group,
    val name: String,
    val room: String,
    val entries: List<KidsAssignmentContentEntry>,
    val link: String,
)
