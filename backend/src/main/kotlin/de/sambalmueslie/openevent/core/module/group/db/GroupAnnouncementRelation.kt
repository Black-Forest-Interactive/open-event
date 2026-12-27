package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupAnnouncement")
@Table(name = "group_announcement")
data class GroupAnnouncementRelation(
    @Column val groupId: Long,
    @Column val announcementId: Long,
)
