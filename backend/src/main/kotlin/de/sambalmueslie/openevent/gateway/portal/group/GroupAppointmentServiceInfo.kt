package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import java.time.LocalDateTime

data class GroupAppointmentServiceInfo(
    val id: Long,
    val title: String,
    val theme: String,
    val start: LocalDateTime,
) {
    companion object {
        fun create(worship: Worship) = GroupAppointmentServiceInfo(worship.id, worship.title, worship.theme, worship.start)
    }
}
