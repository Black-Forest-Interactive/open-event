package de.sambalmueslie.openevent.core.module.worship.kids.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity(name = "KidsAppointment")
@Table(name = "kids_appointment")
data class KidsAppointmentRelation(
    @Id val appointmentId: Long,
    @Column val dayId: Long,
    @Column val children: Int?,
)
