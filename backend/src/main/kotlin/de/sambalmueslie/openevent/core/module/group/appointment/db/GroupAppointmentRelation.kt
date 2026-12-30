package de.sambalmueslie.openevent.core.module.group.appointment.db

import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity(name = "GroupAppointment")
@Table(name = "group_appointment")
data class GroupAppointmentRelation(
    @Id val appointmentId: Long,
    @Column val groupId: Long,
    @Column @Enumerated(EnumType.STRING) val type: GroupAppointmentType,
    @Column val allMembers: Boolean,
    @Column val roomBookingId: Long?,
    @Column val serviceId: Long?,
) {
    fun convert(appointment: Appointment) = GroupAppointment(appointment, groupId, type, allMembers, roomBookingId, serviceId)
}
