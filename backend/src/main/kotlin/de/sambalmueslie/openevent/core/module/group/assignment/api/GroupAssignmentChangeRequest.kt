package de.sambalmueslie.openevent.core.module.group.assignment.api

data class GroupAssignmentChangeRequest(
    val accountId: Long,
    val responsibilityIds: Set<Long>,
)
