package de.sambalmueslie.openevent.core.module.worship.service.api

import java.time.LocalTime

data class WorshipSettings(
    val sendDays: Int?,
    val sendTime: LocalTime,
    val recipients: List<WorshipRecipient>,
)
