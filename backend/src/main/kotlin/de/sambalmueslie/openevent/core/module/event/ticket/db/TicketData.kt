package de.sambalmueslie.openevent.core.module.event.ticket.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "Ticket")
@Table(name = "ticket")
data class TicketData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,

    @Column var registrationId: Long,
    @Column var participantId: Long?,
    @Column var number: Int,
    @Column var token: String,
    @Column var name: String,
    @Column @Enumerated(EnumType.STRING) var status: TicketStatus,
    @Column var checkedIn: LocalDateTime? = null,
    @Column var checkedInBy: Long? = null,
    @Column var entrance: String = "",

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun codePrefix(eventId: Long) = "OE-T-$eventId-"
    }

    fun convert(eventId: Long): Ticket {
        val code = "${codePrefix(eventId)}${number.toString().padStart(4, '0')}"
        return Ticket(id, registrationId, participantId, code, token, name, status, checkedIn, entrance, updated ?: created)
    }

    fun update(name: String, timestamp: LocalDateTime): TicketData {
        this.name = name
        updated = timestamp
        return this
    }

    fun checkIn(accountId: Long, entrance: String, timestamp: LocalDateTime): TicketData {
        checkedIn = timestamp
        checkedInBy = accountId
        this.entrance = entrance
        updated = timestamp
        return this
    }

    fun revertCheckIn(timestamp: LocalDateTime): TicketData {
        checkedIn = null
        checkedInBy = null
        entrance = ""
        updated = timestamp
        return this
    }

    fun update(status: TicketStatus, timestamp: LocalDateTime): TicketData {
        this.status = status
        updated = timestamp
        return this
    }
}
