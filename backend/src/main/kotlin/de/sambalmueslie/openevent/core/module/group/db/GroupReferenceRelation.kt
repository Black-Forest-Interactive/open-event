package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupReference")
@Table(name = "group_reference")
data class GroupReferenceRelation(
    @Column val groupId: Long,
    @Column val referenceId: Long,
    @Column val position: Int,
    @Column val published: Boolean = false,
)
