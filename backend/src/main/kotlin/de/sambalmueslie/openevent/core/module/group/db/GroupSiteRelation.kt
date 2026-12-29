package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.module.group.api.GroupSite
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity(name = "GroupSite")
@Table(name = "group_site")
data class GroupSiteRelation(
    @Id val groupId: Long,
    @Column val siteId: Long,
    @Column val visibleForAll: Boolean,
) {
    fun convert() = GroupSite(siteId, visibleForAll)
}
