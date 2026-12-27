package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantData
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationInfo
import de.sambalmueslie.openevent.core.module.event.share.api.Share
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class ExternalParticipantNotificationHandler(
    private val service: NotificationService,
) : NotificationHandler {


    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ExternalParticipantNotificationHandler::class.java)
        const val KEY_EXTERNAL_PARTICIPANT_CREATED = "external.participant.create"
    }


    override fun getName(): String = ExternalParticipantNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return setOf(
            NotificationTypeChangeRequest(KEY_EXTERNAL_PARTICIPANT_CREATED, "External participant created", ""),
        )
    }

    fun handleCreated(actor: Account, share: Share, event: EventInfo, registration: RegistrationInfo, obj: ExternalParticipantData) {
        val content = ExternalParticipantEventContent(share, event.event, registration.registration, obj)
        service.process(
            NotificationEvent(
                KEY_EXTERNAL_PARTICIPANT_CREATED,
                actor,
                content
            ), getRecipients(actor, obj)
        )
    }

    private fun getRecipients(actor: Account, obj: ExternalParticipantData): Collection<AccountInfo> {
        return listOf(obj.toAccountInfo())
    }
}

private fun ExternalParticipantData.toAccountInfo(): AccountInfo {
    val name = "$firstName $lastName"
    return AccountInfo(-1, name, "", email, firstName, lastName, language)
}
