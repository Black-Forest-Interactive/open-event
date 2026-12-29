package de.sambalmueslie.openevent.core.module.eventvenue.db

import de.sambalmueslie.openevent.common.DataObject
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "SeatHold")
@Table(name = "seat_hold")
data class SeatHoldData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,

    @Column var eventId: Long,
    @Column var token: String,
    @Column var expires: LocalDateTime,

    @Column var created: LocalDateTime
) : DataObject
