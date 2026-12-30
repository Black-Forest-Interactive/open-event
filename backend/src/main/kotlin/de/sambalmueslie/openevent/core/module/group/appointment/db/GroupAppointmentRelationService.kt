package de.sambalmueslie.openevent.core.module.group.appointment.db

import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.db.AppointmentStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.module.group.db.GroupData
import jakarta.inject.Singleton
import java.time.LocalDateTime

@Singleton
class GroupAppointmentRelationService(
    private val repository: GroupAppointmentRelationRepository,
    private val storage: AppointmentStorage,
) {

    fun save(appointment: Appointment, group: Group, type: GroupAppointmentType, allMembers: Boolean, roomBookingId: Long?, serviceId: Long? = null): GroupAppointment {
        val relation = GroupAppointmentRelation(appointment.id, group.id, type, allMembers, roomBookingId, serviceId)
        if (repository.findByAppointmentId(appointment.id) == null) repository.save(relation) else repository.update(relation)
        return relation.convert(appointment)
    }

    fun get(group: Group, id: Long): GroupAppointment? {
        val relation = repository.findByAppointmentId(id)?.takeIf { it.groupId == group.id } ?: return null
        return storage.get(id)?.let { relation.convert(it) }
    }

    fun get(appointment: Appointment): GroupAppointment? {
        return repository.findByAppointmentId(appointment.id)?.convert(appointment)
    }

    fun getByService(serviceId: Long): List<GroupAppointment> = convert(repository.findByServiceId(serviceId))

    fun getWithService(groupIds: Set<Long>): List<GroupAppointment> {
        if (groupIds.isEmpty()) return emptyList()
        return convert(repository.findByGroupIdInAndServiceIdIsNotNull(groupIds))
    }

    private fun convert(relations: List<GroupAppointmentRelation>) = relations.mapNotNull { relation -> storage.get(relation.appointmentId)?.let { relation.convert(it) } }

    fun getUpcoming(groupId: Long, from: LocalDateTime): List<GroupAppointment> {
        val relations = repository.findByGroupId(groupId).associateBy { it.appointmentId }
        return storage.getUpcoming(relations.keys, from).mapNotNull { relations[it.id]?.convert(it) }
    }

    fun delete(data: GroupData) {
        val appointmentIds = repository.findByGroupId(data.id).map { it.appointmentId }
        repository.deleteByGroupId(data.id)
        appointmentIds.forEach { storage.delete(it) }
    }
}
