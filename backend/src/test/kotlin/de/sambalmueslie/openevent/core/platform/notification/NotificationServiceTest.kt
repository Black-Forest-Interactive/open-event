package de.sambalmueslie.openevent.core.platform.notification

import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.ProfileCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTemplate
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationType
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.data.model.Page
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.util.*

class NotificationServiceTest {

    private val typeService = mockk<NotificationTypeCrudService>(relaxed = true)
    private val templateService = mockk<NotificationTemplateCrudService>(relaxed = true)
    private val schemeService = mockk<NotificationSchemeCrudService>(relaxed = true)
    private val renderer = mockk<TemplateRenderer>(relaxed = true)
    private val sender = mockk<MailSender>(relaxed = true)
    private val moduleService = mockk<ModuleService>()

    private val accountStorage = mockk<AccountStorage>()

    private val service = NotificationService(
        mockk<ProfileCrudService>(relaxed = true), typeService, templateService, schemeService,
        mockk<SettingsService>(relaxed = true), renderer, sender, moduleService, accountStorage
    )

    private val recipient = AccountInfo(1, "user", "", "user@test.de", "First", "Last", "de")
    private val event = NotificationEvent("test.key", mockk<Account>(relaxed = true), "content")

    private fun setup(enabled: Boolean, moduleEnabled: Boolean = true) {
        every { accountStorage.get(any<Long>()) } returns null
        every { moduleService.isNotificationEnabled("test.key") } returns moduleEnabled
        every { typeService.findByKey("test.key") } returns NotificationType(1, "test.key", "Test", "", enabled)
        every { templateService.find(any(), Locale.GERMAN) } returns NotificationTemplate(1, "subject", "de", "content", false)
        every { renderer.render(any<NotificationEvent<String>>(), any()) } returns Mail("subject", "content", null)
        every { schemeService.getByType(any(), any()) } returns Page.empty()
    }

    @Test
    fun sendsMailWhenTypeEnabled() {
        setup(true)
        service.process(event, listOf(recipient))
        verify(exactly = 1) { sender.send(any<Mail>(), any<List<MailParticipant>>(), any<List<MailParticipant>>(), any<Boolean>()) }
    }

    @Test
    fun disabledAccountsGetNoMail() {
        setup(true)
        every { accountStorage.get(1) } returns mockk { every { status } returns AccountStatus.DISABLED }
        service.process(event, listOf(recipient))
        service.processPersonal(event, recipient)
        verify(exactly = 0) { sender.send(any<Mail>(), any<List<MailParticipant>>(), any<List<MailParticipant>>(), any<Boolean>()) }
        service.process(event, listOf(recipient, recipient.copy(id = 2, email = "other@test.de")))
        verify(exactly = 1) { sender.send(any<Mail>(), listOf(MailParticipant("First Last", "other@test.de")), any<List<MailParticipant>>(), any<Boolean>()) }
    }

    @Test
    fun personalMailReachesOnlyTheRecipient() {
        setup(true)
        service.processPersonal(event, recipient)
        service.processPersonal(event, recipient.copy(email = ""))
        verify(exactly = 1) { sender.send(any<Mail>(), listOf(MailParticipant("First Last", "user@test.de")), emptyList(), true) }
        verify(exactly = 0) { schemeService.getByType(any(), any()) }
    }

    @Test
    fun skipsMailWhenModuleDisabled() {
        setup(true, false)
        service.process(event, listOf(recipient))
        verify(exactly = 0) { templateService.find(any(), any()) }
        verify(exactly = 0) { sender.send(any<Mail>(), any<List<MailParticipant>>(), any<List<MailParticipant>>(), any<Boolean>()) }
    }

    @Test
    fun skipsMailWhenTypeDisabled() {
        setup(false)
        service.process(event, listOf(recipient))
        verify(exactly = 0) { templateService.find(any(), any()) }
        verify(exactly = 0) { sender.send(any<Mail>(), any<List<MailParticipant>>(), any<List<MailParticipant>>(), any<Boolean>()) }
    }
}
