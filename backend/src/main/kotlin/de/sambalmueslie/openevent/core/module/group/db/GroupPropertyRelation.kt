package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupProperty")
@Table(name = "group_property")
data class GroupPropertyRelation(
    @Column val groupId: Long,
    @Column val propertyId: Long,
    @Column val value: String,
)
