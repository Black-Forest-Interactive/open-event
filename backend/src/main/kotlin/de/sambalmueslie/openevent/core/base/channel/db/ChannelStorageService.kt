package de.sambalmueslie.openevent.core.base.channel.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class ChannelStorageService(
    repository: ChannelRepository,
    converter: ChannelConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Channel, ChannelChangeRequest, ChannelData>(repository, converter, cacheService, Channel::class, logger), ChannelStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ChannelStorageService::class.java)
        private const val OWNER_REFERENCE = "owner"
    }

    override fun create(request: ChannelChangeRequest, owner: Account): Channel {
        return create(request, mapOf(Pair(OWNER_REFERENCE, owner)))
    }

    override fun createData(request: ChannelChangeRequest, properties: Map<String, Any>): ChannelData {
        val owner = properties[OWNER_REFERENCE] as? Account ?: throw InvalidRequestException("Cannot find account")
        return ChannelData.create(owner, request, timeProvider.now())
    }

    override fun updateData(data: ChannelData, request: ChannelChangeRequest): ChannelData {
        return data.update(request, timeProvider.now())
    }
}
