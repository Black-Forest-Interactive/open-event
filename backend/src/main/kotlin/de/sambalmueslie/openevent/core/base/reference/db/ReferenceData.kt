package de.sambalmueslie.openevent.core.base.reference.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Reference")
@Table(name = "reference")
data class ReferenceData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var title: String,
    @Column var url: String,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: ReferenceChangeRequest, timestamp: LocalDateTime): ReferenceData {
            return ReferenceData(
                0,
                request.title,
                request.url,
                timestamp
            )
        }
    }

    fun convert(): Reference {
        return Reference(id, title, url)
    }

    fun update(request: ReferenceChangeRequest, timestamp: LocalDateTime): ReferenceData {
        title = request.title
        url = request.url
        updated = timestamp
        return this
    }
}
