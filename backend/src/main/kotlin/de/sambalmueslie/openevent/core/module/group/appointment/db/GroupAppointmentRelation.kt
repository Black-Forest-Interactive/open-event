package de.sambalmueslie.openevent.core.module.group.appointment.db

import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity(name = "GroupAppointment")
@Table(name = "group_appointment")
data class GroupAppointmentRelation(
    @Id val appointmentId: Long,
    @Column val groupId: Long,
    @Column val allMembers: Boolean,
    @Column val roomBookingId: Long?,
) {
    fun convert(appointment: Appointment) = GroupAppointment(appointment, groupId, allMembers, roomBookingId)
}
