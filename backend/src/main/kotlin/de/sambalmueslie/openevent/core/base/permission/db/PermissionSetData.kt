package de.sambalmueslie.openevent.core.base.permission.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import io.micronaut.data.annotation.TypeDef
import io.micronaut.data.model.DataType
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "PermissionSet")
@Table(name = "permission_set")
data class PermissionSetData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var name: String,
    @Column var description: String,
    @Column @field:TypeDef(type = DataType.JSON) var roles: Set<String>,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: PermissionSetChangeRequest, timestamp: LocalDateTime): PermissionSetData {
            return PermissionSetData(
                0,
                request.name,
                request.description,
                request.roles,
                timestamp
            )
        }
    }

    fun convert(): PermissionSet {
        return PermissionSet(id, name, description, roles)
    }

    fun update(request: PermissionSetChangeRequest, timestamp: LocalDateTime): PermissionSetData {
        name = request.name
        description = request.description
        roles = request.roles
        updated = timestamp
        return this
    }
}
