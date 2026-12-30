package de.sambalmueslie.openevent.core.module.worship.service

import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipRecipient
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipSettings
import de.sambalmueslie.openevent.core.module.worship.service.db.WorshipRecipientData
import de.sambalmueslie.openevent.core.module.worship.service.db.WorshipRecipientRepository
import de.sambalmueslie.openevent.core.module.worship.service.db.WorshipSettingsData
import de.sambalmueslie.openevent.core.module.worship.service.db.WorshipSettingsRepository
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.LocalTime

@Singleton
open class WorshipSettingsService(
    private val repository: WorshipSettingsRepository,
    private val recipientRepository: WorshipRecipientRepository,
) {

    companion object {
        const val MAX_DAYS = 14
        private const val MAX_RECIPIENTS = 20
        private const val MAX_LENGTH = 255
        private val DEFAULT_TIME = LocalTime.of(18, 0)
        private val EMAIL = Regex("[^\\s@,;<>\"]+@[^\\s@,;<>\"]+\\.[^\\s@,;<>\"]+")
        private val CONTROL = Regex("\\p{Cntrl}+")
    }

    fun get(siteId: Long): WorshipSettings {
        val data = repository.findBySiteId(siteId)
        return WorshipSettings(data?.sendDays, data?.sendTime ?: DEFAULT_TIME, recipientRepository.findBySiteIdOrderByEmail(siteId).map { it.convert() })
    }

    @Transactional
    open fun update(siteId: Long, request: WorshipSettings): WorshipSettings {
        val recipients = request.recipients.map { WorshipRecipient(it.email.trim().lowercase(), it.name.replace(CONTROL, " ").trim()) }
        validate(request, recipients)
        val data = WorshipSettingsData(siteId, request.sendDays, request.sendTime)
        if (repository.findBySiteId(siteId) == null) repository.save(data) else repository.update(data)
        recipientRepository.deleteBySiteId(siteId)
        recipients.forEach { recipientRepository.save(WorshipRecipientData(siteId, it.email, it.name)) }
        return get(siteId)
    }

    private fun validate(request: WorshipSettings, recipients: List<WorshipRecipient>) {
        if (request.sendDays != null && request.sendDays !in 0..MAX_DAYS) throw InvalidRequestException("Days are not valid")
        if (recipients.size > MAX_RECIPIENTS) throw InvalidRequestException("Too many recipients")
        if (recipients.distinctBy { it.email }.size != recipients.size) throw InvalidRequestException("Recipients must be different")
        if (recipients.any { !EMAIL.matches(it.email) || it.email.length > MAX_LENGTH || it.name.length > MAX_LENGTH }) throw InvalidRequestException("Recipient is not valid")
    }
}
