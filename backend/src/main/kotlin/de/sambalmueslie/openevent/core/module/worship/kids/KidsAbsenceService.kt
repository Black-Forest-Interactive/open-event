package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.base.absence.AbsenceService
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import jakarta.inject.Singleton

@Singleton
class KidsAbsenceService(private val service: AbsenceService) {

    fun get(appointments: List<Appointment>, accountIds: Set<Long>): Map<Long, Set<Long>> {
        if (appointments.isEmpty()) return emptyMap()
        val absences = service.getBetween(accountIds, appointments.minOf { it.start }.toLocalDate(), appointments.maxOf { it.finish }.toLocalDate())
        return appointments.associate { appointment ->
            val first = appointment.start.toLocalDate()
            val last = appointment.finish.toLocalDate()
            appointment.id to absences.filter { !it.start.isAfter(last) && !it.finish.isBefore(first) }.map { it.accountId }.toSet()
        }
    }
}
