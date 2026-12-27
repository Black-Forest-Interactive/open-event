package de.sambalmueslie.openevent.core.module.group.booking.approval.db

import de.sambalmueslie.openevent.common.DataObject
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "RoomBookingApproval")
@Table(name = "room_booking_approval")
data class RoomBookingApprovalData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var token: String,
    @Column var bookingId: Long,
    @Column var accountId: Long,

    @Column var created: LocalDateTime,
) : DataObject
