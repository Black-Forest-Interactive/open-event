package de.sambalmueslie.openevent.core.module.kids.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "KidsGroupTask")
@Table(name = "kids_group_task")
data class KidsGroupTaskRelation(
    @Column val groupId: Long,
    @Column val responsibilityId: Long,
    @Column val position: Int,
)
