package de.sambalmueslie.openevent.core.property

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.group.db.GroupStorage
import de.sambalmueslie.openevent.core.property.api.Property
import de.sambalmueslie.openevent.core.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.property.api.PropertyType
import de.sambalmueslie.openevent.core.property.db.PropertyStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class PropertyCrudService(
    private val storage: PropertyStorage,
    private val groupStorage: GroupStorage,
) : BaseCrudService<Long, Property, PropertyChangeRequest, PropertyChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(PropertyCrudService::class.java)
        private const val MAX_VALUE_LENGTH = 255
        private const val MAX_DESCRIPTION_LENGTH = 500
    }

    override fun update(actor: Account, id: Long, request: PropertyChangeRequest): Property {
        val existing = storage.get(id)
        if (existing != null && existing.type != request.type && groupStorage.existsByProperty(id)) {
            throw InvalidRequestException("Type of property $id cannot be changed cause it is used by a group")
        }
        return super.update(actor, id, request)
    }

    override fun isValid(request: PropertyChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.description.length > MAX_DESCRIPTION_LENGTH) throw InvalidRequestException("Description is too long")
        val min = request.minValue
        val max = request.maxValue
        if (request.type != PropertyType.NUMBER && (min != null || max != null)) {
            throw InvalidRequestException("Min and max are only allowed for numbers")
        }
        if (min != null && max != null && min > max) throw InvalidRequestException("Min cannot be greater than max")
    }

    fun validateValues(values: Map<Long, String>) {
        val properties = getByIds(values.keys).associateBy { it.id }
        values.forEach { (id, value) ->
            val property = properties[id] ?: throw InvalidRequestException("Cannot find property $id")
            if (!isValidValue(property, value)) throw InvalidRequestException("Invalid value for property ${property.name}")
        }
    }

    private fun isValidValue(property: Property, value: String): Boolean {
        return when (property.type) {
            PropertyType.NUMBER -> {
                val number = value.toIntOrNull() ?: return false
                number >= (property.minValue ?: Int.MIN_VALUE) && number <= (property.maxValue ?: Int.MAX_VALUE)
            }

            PropertyType.BOOLEAN -> value.toBooleanStrictOrNull() != null
            PropertyType.TEXT -> value.isNotBlank() && value.length <= MAX_VALUE_LENGTH
        }
    }
}
