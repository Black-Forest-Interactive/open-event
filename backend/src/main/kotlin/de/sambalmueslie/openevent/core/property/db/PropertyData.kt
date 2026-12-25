package de.sambalmueslie.openevent.core.property.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.property.api.Property
import de.sambalmueslie.openevent.core.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.property.api.PropertyType
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Property")
@Table(name = "property")
data class PropertyData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var name: String,
    @Column @Enumerated(EnumType.STRING) var type: PropertyType,
    @Column var minValue: Int?,
    @Column var maxValue: Int?,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: PropertyChangeRequest, timestamp: LocalDateTime): PropertyData {
            return PropertyData(
                0,
                request.name,
                request.type,
                request.minValue,
                request.maxValue,
                timestamp
            )
        }
    }

    fun convert(): Property {
        return Property(id, name, type, minValue, maxValue)
    }

    fun update(request: PropertyChangeRequest, timestamp: LocalDateTime): PropertyData {
        name = request.name
        type = request.type
        minValue = request.minValue
        maxValue = request.maxValue
        updated = timestamp
        return this
    }
}
