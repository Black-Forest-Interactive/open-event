package de.sambalmueslie.openevent.core.base.responsibility.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Responsibility")
@Table(name = "responsibility")
data class ResponsibilityData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var name: String,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: ResponsibilityChangeRequest, timestamp: LocalDateTime): ResponsibilityData {
            return ResponsibilityData(
                0,
                request.name,
                timestamp
            )
        }
    }

    fun convert(): Responsibility {
        return Responsibility(id, name)
    }

    fun update(request: ResponsibilityChangeRequest, timestamp: LocalDateTime): ResponsibilityData {
        name = request.name
        updated = timestamp
        return this
    }
}
