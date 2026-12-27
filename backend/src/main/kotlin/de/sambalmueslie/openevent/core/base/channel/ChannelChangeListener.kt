package de.sambalmueslie.openevent.core.base.channel

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.channel.api.Channel

interface ChannelChangeListener : BusinessObjectChangeListener<Long, Channel> {
}