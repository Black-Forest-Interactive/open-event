package de.sambalmueslie.openevent.core.base.channel.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelType
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Channel")
@Table(name = "channel")
data class ChannelData(
    @Id @GeneratedValue var id: Long = 0,
    @Column var ownerId: Long,

    @Column @Enumerated(EnumType.STRING) var type: ChannelType,
    @Column var name: String,
    @Column var url: String,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(owner: Account, request: ChannelChangeRequest, timestamp: LocalDateTime): ChannelData {
            return ChannelData(
                0,
                owner.id,
                request.type,
                request.name,
                request.url,
                timestamp
            )
        }
    }

    fun convert(): Channel {
        return Channel(id, ownerId, type, name, url)
    }

    fun update(request: ChannelChangeRequest, timestamp: LocalDateTime): ChannelData {
        type = request.type
        name = request.name
        url = request.url
        updated = timestamp
        return this
    }
}
