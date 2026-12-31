package de.sambalmueslie.openevent.core.module.group.event.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity(name = "GroupEvent")
@Table(name = "group_event")
data class GroupEventRelation(
    @Id val eventId: Long,
    @Column val groupId: Long,
)
