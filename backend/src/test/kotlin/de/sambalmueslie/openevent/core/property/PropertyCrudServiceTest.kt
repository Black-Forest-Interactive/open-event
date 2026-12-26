package de.sambalmueslie.openevent.core.property

import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.group.db.GroupStorage
import de.sambalmueslie.openevent.core.property.api.Property
import de.sambalmueslie.openevent.core.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.property.api.PropertyType
import de.sambalmueslie.openevent.core.property.db.PropertyStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class PropertyCrudServiceTest {

    private val storage = mockk<PropertyStorage>()
    private val groupStorage = mockk<GroupStorage>()
    private val service = PropertyCrudService(storage, groupStorage)

    private val actor = mockk<Account>()
    private val number = Property(1, "focus", PropertyType.NUMBER, 1, 5, "")
    private val flag = Property(2, "childcare", PropertyType.BOOLEAN, null, null, "")
    private val text = Property(3, "motto", PropertyType.TEXT, null, null, "")
    private val unlimited = Property(4, "capacity", PropertyType.NUMBER, null, null, "")

    init {
        every { storage.getByIds(any()) } answers {
            listOf(number, flag, text, unlimited).filter { it.id in firstArg<Set<Long>>() }
        }
    }

    private fun assertInvalid(action: () -> Unit) {
        assertThrows(InvalidRequestException::class.java) { action() }
    }

    @Test
    fun validValues() {
        service.validateValues(emptyMap())
        service.validateValues(mapOf(1L to "1", 2L to "false", 3L to "hello", 4L to "-100"))
        service.validateValues(mapOf(1L to "5", 2L to "true"))
    }

    @Test
    fun invalidValues() {
        listOf(
            1L to "0", 1L to "6", 1L to "2.5", 1L to "", 1L to "abc",
            2L to "yes", 2L to "TRUE",
            3L to " ", 3L to "a".repeat(256),
            99L to "unknown",
        ).forEach { assertInvalid { service.validateValues(mapOf(it)) } }
    }

    @Test
    fun definitionIsValidated() {
        service.isValid(PropertyChangeRequest("focus", PropertyType.NUMBER, 1, 5))
        service.isValid(PropertyChangeRequest("motto", PropertyType.TEXT))
        service.isValid(PropertyChangeRequest("motto", PropertyType.TEXT, description = "a".repeat(500)))
        assertInvalid { service.isValid(PropertyChangeRequest("motto", PropertyType.TEXT, description = "a".repeat(501))) }
        assertInvalid { service.isValid(PropertyChangeRequest(" ", PropertyType.TEXT)) }
        assertInvalid { service.isValid(PropertyChangeRequest("focus", PropertyType.NUMBER, 5, 1)) }
        assertInvalid { service.isValid(PropertyChangeRequest("childcare", PropertyType.BOOLEAN, 0, 1)) }
    }

    @Test
    fun typeOfUsedPropertyCannotBeChanged() {
        val changeType = PropertyChangeRequest("focus", PropertyType.TEXT)
        val rename = PropertyChangeRequest("new", PropertyType.NUMBER, 1, 5)
        val renamed = number.copy(name = "new")
        every { storage.get(1) } returns number
        every { storage.update(1, rename) } returns renamed
        every { storage.update(1, changeType) } returns number.copy(type = PropertyType.TEXT)

        every { groupStorage.existsByProperty(1) } returns true
        assertInvalid { service.update(actor, 1, changeType) }
        assertEquals(renamed, service.update(actor, 1, rename))

        every { groupStorage.existsByProperty(1) } returns false
        assertEquals(PropertyType.TEXT, service.update(actor, 1, changeType).type)
    }
}
