package de.sambalmueslie.openevent.core.module.eventvenue.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.eventvenue.api.HeldPlace
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservation
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationChangeRequest
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "SeatReservation")
@Table(name = "seat_reservation")
data class SeatReservationData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,

    @Column var eventId: Long,
    @Column var name: String,
    @Column var amount: Int,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    fun convert(places: List<HeldPlace>) = SeatReservation(id, name, amount, places)

    fun update(request: SeatReservationChangeRequest, timestamp: LocalDateTime): SeatReservationData {
        name = request.name.trim()
        amount = request.amount
        updated = timestamp
        return this
    }
}
