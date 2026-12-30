package de.sambalmueslie.openevent.core.module.worship.song.api

import de.sambalmueslie.openevent.core.module.site.api.Site

data class SongAccess(
    val site: Site,
    val canManage: Boolean,
)
