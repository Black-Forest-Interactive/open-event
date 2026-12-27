package de.sambalmueslie.openevent.core.base.permission.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "PermissionSetAccount")
@Table(name = "permission_set_account")
data class PermissionSetAccountRelation(
    @Column val permissionSetId: Long,
    @Column val accountId: Long,
)
