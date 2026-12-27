package de.sambalmueslie.openevent.core.base.channel.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class ChannelConverter : DataObjectConverter<Channel, ChannelData> {
    override fun convert(obj: ChannelData): Channel {
        return obj.convert()
    }

    override fun convert(objs: List<ChannelData>): List<Channel> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<ChannelData>): Page<Channel> {
        return page.map { convert(it) }
    }
}
