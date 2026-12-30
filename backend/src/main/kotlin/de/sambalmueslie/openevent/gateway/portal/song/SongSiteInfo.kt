package de.sambalmueslie.openevent.gateway.portal.song

import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.module.worship.song.api.SongAccess

data class SongSiteInfo(
    val id: Long,
    val name: String,
    val canManage: Boolean,
    val folders: List<Reference>,
) {
    companion object {
        fun create(access: SongAccess, folders: List<Reference>) = SongSiteInfo(access.site.id, access.site.name, access.canManage, folders)
    }
}
