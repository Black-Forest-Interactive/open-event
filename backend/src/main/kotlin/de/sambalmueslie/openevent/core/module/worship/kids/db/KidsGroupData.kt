package de.sambalmueslie.openevent.core.module.worship.kids.db

import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity(name = "KidsGroup")
@Table(name = "kids_group")
data class KidsGroupData(
    @Id val groupId: Long,
    @Column val minAge: Int,
    @Column val maxAge: Int,
    @Column val roomId: Long?,
) {
    fun convert(responsibilityIds: List<Long>) = KidsGroup(groupId, minAge, maxAge, roomId, responsibilityIds)
}
