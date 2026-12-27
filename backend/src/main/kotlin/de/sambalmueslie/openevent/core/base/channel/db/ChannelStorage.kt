package de.sambalmueslie.openevent.core.base.channel.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface ChannelStorage : Storage<Long, Channel, ChannelChangeRequest> {
    fun create(request: ChannelChangeRequest, owner: Account): Channel
}
