package de.sambalmueslie.openevent.core.platform.notification.db

import de.sambalmueslie.openevent.common.SimpleDataObject
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationType
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "NotificationType")
@Table(name = "notification_type")
data class NotificationTypeData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,
    @Column var key: String,
    @Column var name: String,
    @Column var description: String,
    @Column var enabled: Boolean = true,

    @Column var created: LocalDateTime = LocalDateTime.now(),
    @Column var updated: LocalDateTime? = null
) : SimpleDataObject<NotificationType> {

    companion object {
        fun create(
            request: NotificationTypeChangeRequest,
            timestamp: LocalDateTime
        ): NotificationTypeData {
            return NotificationTypeData(
                0,
                request.key,
                request.name,
                request.description,
                true,
                timestamp
            )
        }
    }

    override fun convert(): NotificationType {
        return NotificationType(id, key, name, description, enabled)
    }

    fun update(
        request: NotificationTypeChangeRequest,
        timestamp: LocalDateTime
    ): NotificationTypeData {
        key = request.key
        name = request.name
        description = request.description
        updated = timestamp
        return this
    }

    fun setEnabled(value: Boolean, timestamp: LocalDateTime): NotificationTypeData {
        enabled = value
        updated = timestamp
        return this
    }

}
