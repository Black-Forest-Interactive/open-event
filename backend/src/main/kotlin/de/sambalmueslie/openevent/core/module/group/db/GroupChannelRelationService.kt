package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.channel.db.ChannelStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import jakarta.inject.Singleton

@Singleton
class GroupChannelRelationService(
    private val repository: GroupChannelRelationRepository,
    private val storage: ChannelStorage,
) {

    fun assign(group: Group, channel: Channel) {
        if (repository.existsByGroupIdAndChannelId(group.id, channel.id)) return
        repository.save(GroupChannelRelation(group.id, channel.id))
    }

    fun revoke(group: Group, channel: Channel) {
        repository.deleteByGroupIdAndChannelId(group.id, channel.id)
    }

    fun exists(group: Group): Boolean {
        return repository.existsByGroupId(group.id)
    }

    fun get(group: Group): List<Channel> {
        val channelIds = repository.findByGroupId(group.id).map { it.channelId }.toSet()
        return storage.getByIds(channelIds).sortedBy { it.id }
    }

    fun delete(data: GroupData) {
        repository.deleteByGroupId(data.id)
    }
}
