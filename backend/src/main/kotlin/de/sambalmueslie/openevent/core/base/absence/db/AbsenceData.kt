package de.sambalmueslie.openevent.core.base.absence.db

import de.sambalmueslie.openevent.core.base.absence.api.Absence
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDate

@Entity(name = "Absence")
@Table(name = "account_absence")
data class AbsenceData(
    @Id @GeneratedValue var id: Long,
    @Column val accountId: Long,
    @Column val start: LocalDate,
    @Column val finish: LocalDate,
    @Column val note: String,
) {
    fun convert() = Absence(id, accountId, start, finish, note)
}
