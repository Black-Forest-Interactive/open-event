package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.reference.api.Reference
import java.time.LocalDate

data class KidsDayInfo(
    val id: Long,
    val date: LocalDate,
    val theme: String,
    val program: String,
    val note: String,
    val canceled: Boolean,
    val services: List<KidsServiceInfo>,
    val references: List<Reference>,
)
