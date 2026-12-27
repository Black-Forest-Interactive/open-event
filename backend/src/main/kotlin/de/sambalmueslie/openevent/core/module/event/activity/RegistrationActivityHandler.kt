package de.sambalmueslie.openevent.core.module.event.activity

import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateStatus
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationChangeListener
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.activity.ActivitySourceStorage
import de.sambalmueslie.openevent.core.platform.activity.ActivityTypeStorage
import de.sambalmueslie.openevent.core.platform.activity.api.Activity
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.db.ActivitySubscriberRelationService
import de.sambalmueslie.openevent.core.platform.activity.handler.BaseActivityHandler
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton
class RegistrationActivityHandler(
    private val registrationService: RegistrationCrudService,
    service: ActivityCrudService,
    typeStorage: ActivityTypeStorage,
    sourceStorage: ActivitySourceStorage,
    subscriberService: ActivitySubscriberRelationService,

    private val eventService: EventCrudService,
) : BaseActivityHandler(service, typeStorage, sourceStorage, subscriberService, logger), RegistrationChangeListener {

    companion object {
        private val logger = LoggerFactory.getLogger(RegistrationActivityHandler::class.java)
        val SOURCE = "registration"
        private val TYPE_PARTICIPANT_ACCEPTED = "registration.participant.accepted"
        private val TYPE_PARTICIPANT_CHANGED = "registration.participant.changed"
        private val TYPE_PARTICIPANT_DECLINED = "registration.participant.declined"
    }

    override fun getSourceKey(): String {
        return SOURCE
    }

    override fun getTypes(): Set<String> = setOf(
        TYPE_PARTICIPANT_ACCEPTED, TYPE_PARTICIPANT_CHANGED, TYPE_PARTICIPANT_DECLINED
    )

    override fun registerListener() {
        registrationService.register(this)
    }

    override fun participantCreated(
        actor: Account,
        registration: Registration,
        participant: Participant,
        status: ParticipateStatus
    ) {
        val type = when (status) {
            ParticipateStatus.ACCEPTED -> TYPE_PARTICIPANT_ACCEPTED
            ParticipateStatus.WAITING_LIST -> TYPE_PARTICIPANT_ACCEPTED
            ParticipateStatus.WAITING_LIST_DECREASE_SIZE -> TYPE_PARTICIPANT_ACCEPTED
            else -> null
        } ?: return
        createActivity(actor, registration, participant, type)
    }

    override fun participantChanged(
        actor: Account,
        registration: Registration,
        participant: Participant,
        status: ParticipateStatus
    ) {
        val type = when (status) {
            ParticipateStatus.ACCEPTED -> TYPE_PARTICIPANT_CHANGED
            ParticipateStatus.WAITING_LIST -> TYPE_PARTICIPANT_CHANGED
            ParticipateStatus.WAITING_LIST_DECREASE_SIZE -> TYPE_PARTICIPANT_CHANGED
            else -> null
        } ?: return
        createActivity(actor, registration, participant, type)
    }

    override fun participantRemoved(actor: Account, registration: Registration, participant: Participant, cancel: ParticipantCancelRequest?) {
        createActivity(actor, registration, participant, TYPE_PARTICIPANT_DECLINED)
    }


    private fun createActivity(actor: Account, registration: Registration, participant: Participant, type: String) {
        val event = eventService.get(registration.eventId) ?: return logger.error("[${registration.id}] cannot find event for registration")
        val request = ActivityChangeRequest("${event.title} - ${participant.author.getTitle()}", event.id)
        val activity = create(actor, request, type) ?: return
        // only the organizer: the other participants don't need to know who else (by name) takes part
        notify(actor, activity, setOf(event.owner.id))
    }
}
