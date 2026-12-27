package de.sambalmueslie.openevent.core.module.group.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupSchedule")
@Table(name = "group_schedule")
data class GroupScheduleRelation(
    @Column val groupId: Long,
    @Column val scheduleId: Long,
)
