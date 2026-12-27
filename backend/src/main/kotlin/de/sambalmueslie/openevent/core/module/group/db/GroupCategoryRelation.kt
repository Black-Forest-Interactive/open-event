package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupCategory")
@Table(name = "group_category")
data class GroupCategoryRelation(
    @Column val groupId: Long,
    @Column val categoryId: Long,
)
