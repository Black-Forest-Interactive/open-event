package de.sambalmueslie.openevent.core.module.event.ticket

import de.sambalmueslie.openevent.config.AppConfig
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.db.EventStorage
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings
import de.sambalmueslie.openevent.core.module.event.ticket.db.TicketSettingsData
import de.sambalmueslie.openevent.core.module.event.ticket.db.TicketSettingsRepository
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Singleton
class TicketSettingsService(
    private val repository: TicketSettingsRepository,
    private val eventStorage: EventStorage,
    private val timeProvider: TimeProvider,
    private val config: AppConfig,
) {

    companion object {
        private val EVENT_ZONE = ZoneId.of("Europe/Berlin")
        private val admissionFormatter = DateTimeFormatter.ofPattern("HH:mm 'Uhr'")
    }

    fun get(registration: Registration): TicketSettings {
        return repository.findById(registration.id).orElse(null)?.convert() ?: TicketSettings()
    }

    fun set(registration: Registration, settings: TicketSettings): TicketSettings {
        validate(settings)
        val timestamp = timeProvider.now()
        val existing = repository.findById(registration.id).orElse(null)
        if (existing != null) return repository.update(existing.update(settings, timestamp)).convert()
        val data = TicketSettingsData(registration.id, settings.waitingList, settings.cancelMinutes, settings.admissionMinutes, settings.maxPerRegistration, timestamp)
        return repository.save(data).convert()
    }

    fun isWaitingListAllowed(registration: Registration): Boolean {
        return !registration.ticketsEnabled || get(registration).waitingList
    }

    fun getMaxSize(registration: Registration): Int {
        return get(registration).maxPerRegistration ?: config.maxParticipantSize
    }

    fun validateSize(registration: Registration, size: Long, currentSize: Long) {
        if (!registration.ticketsEnabled || size <= currentSize) return
        val limit = get(registration).maxPerRegistration ?: return
        if (size > limit) throw InvalidRequestException("Only $limit tickets per registration")
    }

    fun validateCancel(registration: Registration) {
        if (!isCancelable(registration)) throw InvalidRequestException("Tickets cannot be canceled anymore")
    }

    fun isCancelable(registration: Registration): Boolean {
        if (!registration.ticketsEnabled) return true
        val minutes = get(registration).cancelMinutes ?: return false
        val event = eventStorage.get(registration.eventId) ?: return true
        return isBeforeStart(event, minutes)
    }

    fun isBeforeStart(event: Event, minutes: Int = 0): Boolean {
        val start = event.start.atZone(EVENT_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime()
        return !timeProvider.now().isAfter(start.minusMinutes(minutes.toLong()))
    }

    fun getAdmission(registration: Registration, event: Event): String? {
        val minutes = get(registration).admissionMinutes ?: return null
        return admissionFormatter.format(event.start.minusMinutes(minutes.toLong()))
    }

    fun validate(settings: TicketSettings) {
        if ((settings.cancelMinutes ?: 0) < 0) throw InvalidRequestException("Cancel minutes must not be negative")
        if ((settings.admissionMinutes ?: 0) < 0) throw InvalidRequestException("Admission minutes must not be negative")
        val limit = settings.maxPerRegistration ?: return
        if (limit !in 1..config.maxParticipantSize) throw InvalidRequestException("Tickets per registration must be between 1 and ${config.maxParticipantSize}")
    }
}
