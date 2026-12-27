package de.sambalmueslie.openevent.core.module.group.api

data class VenueAccess(
    val groups: List<Group>,
    val locked: Boolean,
)
