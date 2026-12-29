package de.sambalmueslie.openevent.core.module.event.ticket.db

import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "TicketSettings")
@Table(name = "ticket_settings")
data class TicketSettingsData(
    @Id var registrationId: Long,
    @Column var waitingList: Boolean,
    @Column var cancelMinutes: Int?,
    @Column var admissionMinutes: Int?,
    @Column var maxPerRegistration: Int?,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) {
    fun convert() = TicketSettings(waitingList, cancelMinutes, admissionMinutes, maxPerRegistration)

    fun update(settings: TicketSettings, timestamp: LocalDateTime): TicketSettingsData {
        waitingList = settings.waitingList
        cancelMinutes = settings.cancelMinutes
        admissionMinutes = settings.admissionMinutes
        maxPerRegistration = settings.maxPerRegistration
        updated = timestamp
        return this
    }
}
