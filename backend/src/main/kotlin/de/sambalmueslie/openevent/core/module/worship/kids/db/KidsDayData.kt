package de.sambalmueslie.openevent.core.module.worship.kids.db

import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDay
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDate

@Entity(name = "KidsDay")
@Table(name = "kids_day")
data class KidsDayData(
    @Id @GeneratedValue var id: Long,
    @Column val groupId: Long,
    @Column val date: LocalDate,
    @Column val theme: String,
    @Column val program: String,
    @Column val note: String,
    @Column val canceled: Boolean,
) {
    fun convert() = KidsDay(id, groupId, date, theme, program, note, canceled)
}
