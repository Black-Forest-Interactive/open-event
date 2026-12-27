package de.sambalmueslie.openevent.core.base.channel

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelType
import de.sambalmueslie.openevent.core.base.channel.db.ChannelStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.net.URI

@Singleton
class ChannelCrudService(
    private val storage: ChannelStorage
) : BaseCrudService<Long, Channel, ChannelChangeRequest, ChannelChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ChannelCrudService::class.java)
        private const val MAX_URL_LENGTH = 255
    }

    fun create(actor: Account, request: ChannelChangeRequest): Channel {
        isValid(request)
        val result = storage.create(request, actor)
        notifyCreated(actor, result)
        return result
    }

    override fun isValid(request: ChannelChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.url.length > MAX_URL_LENGTH) throw InvalidRequestException("Url is too long")
        if (!isValidUrl(request)) throw InvalidRequestException("Url is not valid for type ${request.type}")
    }

    private fun isValidUrl(request: ChannelChangeRequest): Boolean {
        val uri = runCatching { URI(request.url) }.getOrNull() ?: return false
        return when (request.type) {
            ChannelType.MAIL -> uri.scheme == "mailto" && uri.schemeSpecificPart.contains("@")
            else -> uri.scheme == "https" && !uri.host.isNullOrBlank()
        }
    }
}
