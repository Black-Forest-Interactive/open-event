package de.sambalmueslie.openevent.gateway.backoffice

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.core.platform.module.api.ModuleInfo
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.gateway.backoffice.module.ModuleGuardService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditLogger
import de.sambalmueslie.openevent.integration.getAuthentication
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ModuleGuardServiceTest {

    private val service = mockk<ModuleService>()
    private val logger = mockk<AuditLogger>()
    private val audit = mockk<AuditService> { every { getLogger(any()) } returns logger }
    private val guard = ModuleGuardService(service, audit)
    private val admin = getAuthentication("admin@test.de", "settings.admin")
    private val user = getAuthentication("user@test.de", "settings.read", "event.admin")

    @Test
    fun permissionIsRequired() {
        assertThrows<InsufficientPermissionsException> { guard.getAll(user) }
        assertThrows<InsufficientPermissionsException> { guard.setEnabled(user, "event", PatchRequest(false)) }
        verify(exactly = 0) { service.setEnabled(any(), any()) }
    }

    @Test
    fun changesAreAudited() {
        every { service.setEnabled("event", false) } returns ModuleInfo("event", false)
        every { logger.traceAction(admin, AuditAction.MODULE_ENABLED_CHANGED, "event", any<Any>(), any<() -> ModuleInfo?>()) } answers { arg<() -> ModuleInfo?>(4)() }

        assertEquals(ModuleInfo("event", false), guard.setEnabled(admin, "event", PatchRequest(false)))
        verify(exactly = 1) { logger.traceAction(admin, AuditAction.MODULE_ENABLED_CHANGED, "event", any<Any>(), any<() -> ModuleInfo?>()) }
    }
}
