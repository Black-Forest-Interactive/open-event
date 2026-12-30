package de.sambalmueslie.openevent.core.module.worship.service.api

import de.sambalmueslie.openevent.core.module.site.api.Site

data class WorshipAccess(
    val site: Site,
    val canManage: Boolean,
)
