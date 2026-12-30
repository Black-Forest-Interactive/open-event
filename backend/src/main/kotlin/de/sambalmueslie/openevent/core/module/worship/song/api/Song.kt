package de.sambalmueslie.openevent.core.module.worship.song.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Song(
    override val id: Long,
    val siteId: Long,
    val title: String,
    val author: String,
    val key: String?,
    val meter: String?,
    val tempo: Int?,
    val duration: Int?,
    val tags: List<String>,
) : BusinessObject<Long>
