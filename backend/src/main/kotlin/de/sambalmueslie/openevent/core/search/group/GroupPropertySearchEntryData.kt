package de.sambalmueslie.openevent.core.search.group

import de.sambalmueslie.openevent.core.group.api.GroupProperty
import de.sambalmueslie.openevent.core.property.api.PropertyType
import de.sambalmueslie.openevent.core.search.api.GroupSearchEntryProperty
import kotlinx.serialization.Serializable

@Serializable
data class GroupPropertySearchEntryData(
    var id: Long,
    var name: String,
    var type: PropertyType,
    var value: String,
    var numberValue: Int?,
) {
    fun convert(): GroupSearchEntryProperty {
        return GroupSearchEntryProperty(id, name, type, value)
    }

    companion object {
        fun create(data: GroupProperty): GroupPropertySearchEntryData {
            val property = data.property
            return GroupPropertySearchEntryData(
                property.id,
                property.name,
                property.type,
                data.value,
                if (property.type == PropertyType.NUMBER) data.value.toIntOrNull() else null,
            )
        }
    }
}
