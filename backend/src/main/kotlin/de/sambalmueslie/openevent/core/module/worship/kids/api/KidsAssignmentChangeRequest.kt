package de.sambalmueslie.openevent.core.module.worship.kids.api

data class KidsAssignmentChangeRequest(
    val responsibilityId: Long?,
    val accountId: Long?,
    val name: String = "",
    val amount: Int = 1,
)
