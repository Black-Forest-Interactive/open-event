package de.sambalmueslie.openevent.core.channel

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.channel.api.Channel

interface ChannelChangeListener : BusinessObjectChangeListener<Long, Channel> {
}