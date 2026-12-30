package de.sambalmueslie.openevent.core.module.group.assignment.db

import de.sambalmueslie.openevent.core.module.group.assignment.api.GroupAssignment
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "GroupAssignment")
@Table(name = "group_assignment")
data class GroupAssignmentRelation(
    @Column val appointmentId: Long,
    @Column val accountId: Long,
    @Column val responsibilityId: Long,
) {
    fun convert() = GroupAssignment(appointmentId, accountId, responsibilityId)
}
