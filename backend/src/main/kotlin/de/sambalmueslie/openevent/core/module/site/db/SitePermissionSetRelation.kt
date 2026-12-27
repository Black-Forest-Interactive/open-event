package de.sambalmueslie.openevent.core.module.site.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "SitePermissionSet")
@Table(name = "site_permission_set")
data class SitePermissionSetRelation(
    @Column val siteId: Long,
    @Column val permissionSetId: Long,
)
