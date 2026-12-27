package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupAudience")
@Table(name = "group_audience")
data class GroupAudienceRelation(
    @Column val groupId: Long,
    @Column val audienceId: Long,
)
