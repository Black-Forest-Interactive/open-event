package de.sambalmueslie.openevent.core.module.group.task.db

import de.sambalmueslie.openevent.core.module.group.task.api.GroupTask
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupTask")
@Table(name = "group_task")
data class GroupTaskRelation(
    @Column val groupId: Long,
    @Column val responsibilityId: Long,
    @Column val needed: Int,
    @Column val position: Int,
) {
    fun convert() = GroupTask(responsibilityId, needed)
}
