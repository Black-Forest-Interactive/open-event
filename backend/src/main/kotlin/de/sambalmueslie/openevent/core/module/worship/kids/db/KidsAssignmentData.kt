package de.sambalmueslie.openevent.core.module.worship.kids.db

import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsAssignment
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "KidsAssignment")
@Table(name = "kids_assignment")
data class KidsAssignmentData(
    @Id @GeneratedValue var id: Long,
    @Column val appointmentId: Long,
    @Column val responsibilityId: Long?,
    @Column val accountId: Long?,
    @Column val name: String,
    @Column val amount: Int,
    @Column val notified: LocalDateTime?,
    @Column val reminded: LocalDateTime? = null,
) {
    fun convert() = KidsAssignment(id, appointmentId, responsibilityId, accountId, name, amount, notified, reminded)
}
