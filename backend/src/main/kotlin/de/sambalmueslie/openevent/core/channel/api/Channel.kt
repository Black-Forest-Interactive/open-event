package de.sambalmueslie.openevent.core.channel.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Channel(
    override val id: Long,
    val ownerId: Long,
    val type: ChannelType,
    val name: String,
    val url: String,
) : BusinessObject<Long>
