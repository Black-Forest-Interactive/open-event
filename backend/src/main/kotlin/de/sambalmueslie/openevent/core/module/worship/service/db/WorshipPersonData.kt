package de.sambalmueslie.openevent.core.module.worship.service.db

import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPerson
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity(name = "WorshipServicePerson")
@Table(name = "worship_service_person")
data class WorshipPersonData(
    @Id @GeneratedValue var id: Long,
    @Column val serviceId: Long,
    @Column val position: Int,
    @Column val task: String,
    @Column val accountId: Long?,
    @Column val name: String,
) {
    fun convert() = WorshipPerson(id, serviceId, task, accountId, name)
}
