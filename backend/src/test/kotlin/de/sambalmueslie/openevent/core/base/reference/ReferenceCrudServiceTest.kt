package de.sambalmueslie.openevent.core.base.reference

import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ReferenceCrudServiceTest {

    private val service = ReferenceCrudService(mockk())
    private val link = ReferenceChangeRequest("plan", "https://example.com/plan?a=1#b")

    @Test
    fun onlyHttpsReferencesAreValid() {
        service.isValid(link)
        listOf(
            link.copy(title = " "),
            link.copy(title = "a".repeat(256)),
            link.copy(section = "a".repeat(256)),
            link.copy(description = "a".repeat(256)),
            link.copy(url = ""),
            link.copy(url = "example.com"),
            link.copy(url = "http://example.com"),
            link.copy(url = "javascript:alert(1)"),
            link.copy(url = "https://"),
            link.copy(url = "https://example.com/" + "a".repeat(2000)),
        ).forEach { assertThrows(InvalidRequestException::class.java, { service.isValid(it) }, it.url) }
    }
}
