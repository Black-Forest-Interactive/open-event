package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupPermissionSet")
@Table(name = "group_permission_set")
data class GroupPermissionSetRelation(
    @Column val groupId: Long,
    @Column val permissionSetId: Long,
)
