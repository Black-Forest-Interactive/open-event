package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupChannel")
@Table(name = "group_channel")
data class GroupChannelRelation(
    @Column val groupId: Long,
    @Column val channelId: Long,
)
