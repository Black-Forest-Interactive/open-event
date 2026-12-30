package de.sambalmueslie.openevent.core.module.worship.kids.api

data class KidsGroup(
    val groupId: Long,
    val minAge: Int,
    val maxAge: Int,
    val roomId: Long?,
    val responsibilityIds: List<Long>,
)
