package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "VenueAccess")
@Table(name = "venue_access")
data class VenueAccessRelation(
    @Column val venueId: Long,
    @Column val groupId: Long,
)
