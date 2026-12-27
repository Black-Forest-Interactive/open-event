package de.sambalmueslie.openevent.core.base.channel.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class ChannelChangeRequest(
    val type: ChannelType,
    val name: String,
    val url: String,
) : BusinessObjectChangeRequest
