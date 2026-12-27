package de.sambalmueslie.openevent.gateway.backoffice

import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantAddRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateRequest
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.gateway.backoffice.registration.RegistrationGuardService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditLogger
import de.sambalmueslie.openevent.integration.getAuthentication
import io.micronaut.security.authentication.Authentication
import io.mockk.Called
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows

class RegistrationGuardServiceTest {

    private val registrationService = mockk<RegistrationCrudService>(relaxed = true)
    private val accountService = mockk<AccountCrudService>(relaxed = true)
    private val logger = mockk<AuditLogger>()
    private val audit = mockk<AuditService> { every { getLogger(any()) } returns logger }
    private val guard = RegistrationGuardService(registrationService, accountService, audit)

    // every portal member has these roles, so they must not open the backoffice
    private val member = getAuthentication("member@test.de", "registration.read", "registration.write")
    private val admin = getAuthentication("admin@test.de", "registration.admin")

    private val participate = ParticipateRequest(1, "")
    private val operations = mapOf<String, (Authentication) -> Any?>(
        "get" to { guard.get(it, 1) },
        "getInfo" to { guard.getInfo(it, 1) },
        "getDetails" to { guard.getDetails(it, 1) },
        "addParticipant by account" to { guard.addParticipant(it, 1, 2, participate) },
        "addParticipant manual" to { guard.addParticipant(it, 1, ParticipantAddRequest("First", "Last", "other@test.de", "", "", 1, "")) },
        "changeParticipant" to { guard.changeParticipant(it, 1, 3, participate) },
        "removeParticipant" to { guard.removeParticipant(it, 1, 3) },
    )

    @BeforeEach
    fun setup() {
        every { registrationService.get(any<Long>()) } returns null
        every { accountService.get(any<Long>()) } returns mockk<Account>()
        every { logger.traceAction<Any>(any(), any(), any(), any<() -> Any?>()) } answers { arg<() -> Any?>(3).invoke() }
        every { logger.traceAction<Any, Any>(any(), any(), any(), any(), any<() -> Any?>()) } answers { arg<() -> Any?>(4).invoke() }
    }

    @TestFactory
    fun memberIsRejected(): List<DynamicTest> = operations.map { (name, call) ->
        dynamicTest(name) {
            assertThrows<InsufficientPermissionsException> { call(member) }
            verify { listOf(registrationService, accountService) wasNot Called }
        }
    }

    @TestFactory
    fun adminIsAllowed(): List<DynamicTest> = operations.map { (name, call) ->
        dynamicTest(name) {
            clearMocks(registrationService, answers = false)
            call(admin)
            assertThrows<AssertionError> { verify { registrationService wasNot Called } }
        }
    }
}
