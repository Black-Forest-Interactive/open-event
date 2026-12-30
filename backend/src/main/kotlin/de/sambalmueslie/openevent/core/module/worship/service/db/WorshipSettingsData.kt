package de.sambalmueslie.openevent.core.module.worship.service.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalTime

@Entity(name = "WorshipServiceSettings")
@Table(name = "worship_service_settings")
data class WorshipSettingsData(
    @Id val siteId: Long,
    @Column val sendDays: Int?,
    @Column val sendTime: LocalTime,
)
