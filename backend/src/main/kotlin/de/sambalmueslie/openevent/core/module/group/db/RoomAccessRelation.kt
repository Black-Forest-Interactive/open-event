package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "RoomAccess")
@Table(name = "room_access")
data class RoomAccessRelation(
    @Column val roomId: Long,
    @Column val groupId: Long,
)
