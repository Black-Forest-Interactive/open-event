package de.sambalmueslie.openevent.gateway.portal.worship

import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipAccess

data class WorshipSiteInfo(
    val id: Long,
    val name: String,
    val canManage: Boolean,
) {
    companion object {
        fun create(access: WorshipAccess) = WorshipSiteInfo(access.site.id, access.site.name, access.canManage)
    }
}
