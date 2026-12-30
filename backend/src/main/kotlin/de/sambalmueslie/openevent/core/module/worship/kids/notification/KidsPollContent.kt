package de.sambalmueslie.openevent.core.module.worship.kids.notification

import de.sambalmueslie.openevent.core.module.group.api.Group

data class KidsPollContent(
    val group: Group,
    val name: String,
    val from: String,
    val until: String,
    val amount: Int,
    val respondUntil: String,
    val link: String,
)
