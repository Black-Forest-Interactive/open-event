package de.sambalmueslie.openevent.core.base.area

import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.area.db.AreaStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class AreaCrudServiceTest {

    private val service = AreaCrudService(mockk<AreaStorage>())
    private val request = AreaChangeRequest("Weststadt", 49.0, 8.4, 1500)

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
