package de.sambalmueslie.openevent.core.module.worship.song.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class SongChangeRequest(
    val title: String,
    val author: String,
    val key: String? = null,
    val meter: String? = null,
    val tempo: Int? = null,
    val duration: Int? = null,
    val tags: List<String> = emptyList(),
) : BusinessObjectChangeRequest
