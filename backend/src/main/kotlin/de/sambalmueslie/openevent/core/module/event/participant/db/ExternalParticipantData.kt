package de.sambalmueslie.openevent.core.module.event.participant.db

import de.sambalmueslie.openevent.core.formatTimestamp
import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.participant.api.ExternalParticipantAddRequest
import io.micronaut.data.annotation.TypeDef
import io.micronaut.data.model.DataType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@Entity(name = "ExternalParticipant")
@Table(name = "participant_external")
data class ExternalParticipantData(
    @Id var id: String,

    @Column var eventId: Long,

    @Column var firstName: String,
    @Column var lastName: String,
    @Column var email: String,
    @Column var phone: String,
    @Column var mobile: String,
    @Column var language: String,
    @Column var size: Long,

    @Column var expires: LocalDateTime,
    @Column var code: String,
    @Column var invalidConfirmationTrials: Int,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime?,

    @Column @field:TypeDef(type = DataType.JSON) var names: List<String> = emptyList(),
    @Column var privacyConfirmed: LocalDateTime? = null,
    @Column var placesHeld: Boolean = false,
    @Column var seatHoldToken: String? = null,

) {
    companion object {
        private val LOCAL_ZONE = ZoneId.of("Europe/Berlin")

        fun create(
            id: String,
            event: EventInfo,
            request: ExternalParticipantAddRequest,
            lang: String,
            code: String,
            expires: LocalDateTime,
            timestamp: LocalDateTime,
            placesHeld: Boolean = false,
        ): ExternalParticipantData {
            return ExternalParticipantData(
                id, event.event.id,
                request.firstName, request.lastName, request.email, request.phone, request.mobile, lang, request.size,
                expires, code, 0, timestamp, null,
                request.names, timestamp.takeIf { request.privacyConfirmed }, placesHeld, request.seatHoldToken.takeIf { placesHeld }
            )
        }
    }

    fun updateExpires(expiresTimestamp: LocalDateTime, timestamp: LocalDateTime): ExternalParticipantData {
        this.expires = expiresTimestamp
        this.updated = timestamp
        return this
    }

    fun isExpired(timestamp: LocalDateTime) = !expires.isAfter(timestamp)

    fun format() = formatTimestamp(expires.atOffset(ZoneOffset.UTC).atZoneSameInstant(LOCAL_ZONE).toLocalDateTime())

}
