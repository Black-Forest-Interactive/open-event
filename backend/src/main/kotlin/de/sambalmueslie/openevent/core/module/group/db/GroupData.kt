package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Group")
@Table(name = "groups")
data class GroupData(
    @Id @GeneratedValue var id: Long = 0,

    @Column @Enumerated(EnumType.STRING) var type: GroupType,
    @Column var title: String,
    @Column var shortText: String,
    @Column var longText: String,
    @Column @Enumerated(EnumType.STRING) var status: GroupStatus,
    @Column var areaId: Long,
    @Column var openForRequests: Boolean,
    @Column var maxMembers: Int?,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: GroupChangeRequest, timestamp: LocalDateTime): GroupData {
            return GroupData(
                0,
                request.type,
                request.title,
                request.shortText,
                request.longText,
                request.status,
                request.areaId,
                request.openForRequests,
                request.maxMembers,
                timestamp
            )
        }
    }

    fun convert(): Group {
        return Group(id, type, title, shortText, longText, status, areaId, openForRequests, maxMembers)
    }

    fun update(request: GroupChangeRequest, timestamp: LocalDateTime): GroupData {
        type = request.type
        title = request.title
        shortText = request.shortText
        longText = request.longText
        status = request.status
        areaId = request.areaId
        openForRequests = request.openForRequests
        maxMembers = request.maxMembers
        updated = timestamp
        return this
    }
}
