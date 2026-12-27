package de.sambalmueslie.openevent.core.module.site.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteChangeRequest
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Site")
@Table(name = "site")
data class SiteData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var name: String,
    @Column var description: String,
    @Column @Enumerated(EnumType.STRING) var status: SiteStatus,
    @Column var imageUrl: String,
    @Column var addressId: Long,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: SiteChangeRequest, address: Address, timestamp: LocalDateTime): SiteData {
            return SiteData(
                0,
                request.name,
                request.description,
                request.status,
                request.imageUrl,
                address.id,
                timestamp
            )
        }
    }

    fun convert(): Site {
        return Site(id, name, description, status, imageUrl, addressId)
    }

    fun update(request: SiteChangeRequest, timestamp: LocalDateTime): SiteData {
        name = request.name
        description = request.description
        status = request.status
        imageUrl = request.imageUrl
        updated = timestamp
        return this
    }
}
