package de.sambalmueslie.openevent.core.base.area.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Area")
@Table(name = "area")
data class AreaData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var name: String,
    @Column var lat: Double,
    @Column var lon: Double,
    @Column var radius: Int,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: AreaChangeRequest, timestamp: LocalDateTime): AreaData {
            return AreaData(
                0,
                request.name,
                request.lat,
                request.lon,
                request.radius,
                timestamp
            )
        }
    }

    fun convert(): Area {
        return Area(id, name, lat, lon, radius)
    }

    fun update(request: AreaChangeRequest, timestamp: LocalDateTime): AreaData {
        name = request.name
        lat = request.lat
        lon = request.lon
        radius = request.radius
        updated = timestamp
        return this
    }
}
