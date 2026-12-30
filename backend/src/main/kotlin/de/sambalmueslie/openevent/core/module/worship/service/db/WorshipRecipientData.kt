package de.sambalmueslie.openevent.core.module.worship.service.db

import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipRecipient
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "WorshipServiceRecipient")
@Table(name = "worship_service_recipient")
data class WorshipRecipientData(
    @Column val siteId: Long,
    @Column val email: String,
    @Column val name: String,
) {
    fun convert() = WorshipRecipient(email, name)
}
