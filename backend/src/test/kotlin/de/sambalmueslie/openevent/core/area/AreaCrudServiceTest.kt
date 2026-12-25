package de.sambalmueslie.openevent.core.area

import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.area.api.Area
import de.sambalmueslie.openevent.core.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.area.db.AreaStorage
import de.sambalmueslie.openevent.core.group.db.GroupStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class AreaCrudServiceTest {

    private val storage = mockk<AreaStorage>()
    private val groupStorage = mockk<GroupStorage>()
    private val service = AreaCrudService(storage, groupStorage)

    private val actor = mockk<Account>()
    private val area = Area(5, "Weststadt", 49.0, 8.4, 1500)
    private val request = AreaChangeRequest("Weststadt", 49.0, 8.4, 1500)

    @Test
    fun usedAreaCannotBeDeleted() {
        every { groupStorage.existsByArea(5) } returns true

        assertThrows(InvalidRequestException::class.java) { service.delete(actor, 5) }
        verify(exactly = 0) { storage.delete(any()) }
    }

    @Test
    fun unusedAreaCanBeDeleted() {
        every { groupStorage.existsByArea(5) } returns false
        every { storage.delete(5) } returns area

        assertEquals(area, service.delete(actor, 5))
    }

    @Test
    fun invalidRequestsAreRejected() {
        service.isValid(request)
        listOf(
            request.copy(name = " "),
            request.copy(lat = 90.1),
            request.copy(lon = -180.1),
            request.copy(lat = Double.NaN),
            request.copy(radius = 0),
        ).forEach { assertThrows(InvalidRequestException::class.java) { service.isValid(it) } }
    }
}
