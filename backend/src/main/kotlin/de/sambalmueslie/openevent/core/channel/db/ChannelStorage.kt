package de.sambalmueslie.openevent.core.channel.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.channel.api.Channel
import de.sambalmueslie.openevent.core.channel.api.ChannelChangeRequest

interface ChannelStorage : Storage<Long, Channel, ChannelChangeRequest> {
    fun create(request: ChannelChangeRequest, owner: Account): Channel
}
