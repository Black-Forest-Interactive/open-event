package de.sambalmueslie.openevent.core.module.event.notification


import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantTrust
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateStatus
import de.sambalmueslie.openevent.core.module.event.participant.review.ParticipantReviewService
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationChangeListener
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.cancel.TicketCancelService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class RegistrationNotificationHandler(
    private val registrationService: RegistrationCrudService,
    private val eventService: EventCrudService,
    private val service: NotificationService,
    private val ticketMailService: TicketMailService,
    private val reviewService: ParticipantReviewService,
    private val cancelService: TicketCancelService,
    private val timeProvider: TimeProvider,
) : NotificationHandler, RegistrationChangeListener {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(RegistrationNotificationHandler::class.java)
        const val KEY_REGISTRATION_CREATED = "registration.create"
        const val KEY_REGISTRATION_UPDATED = "registration.update"
        const val KEY_REGISTRATION_DELETED = "registration.delete"
        const val KEY_PARTICIPANT_CHANGED = "registration.participant.changed"
        const val KEY_PARTICIPANT_REMOVED = "registration.participant.removed"
        const val KEY_PARTICIPANT_ACCEPTED = "registration.participant.accepted"
        const val KEY_PARTICIPANT_DECLINED = "registration.participant.declined"
        const val KEY_PARTICIPANT_REVIEW = "registration.participant.review"
        const val KEY_PARTICIPANT_WAITLIST = "registration.participant.waitlist"
    }

    override fun getName(): String = RegistrationNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return setOf(
            NotificationTypeChangeRequest(KEY_REGISTRATION_CREATED, "Registration created", ""),
            NotificationTypeChangeRequest(KEY_REGISTRATION_UPDATED, "Registration changed", ""),
            NotificationTypeChangeRequest(KEY_REGISTRATION_DELETED, "Registration deleted", ""),
            NotificationTypeChangeRequest(KEY_PARTICIPANT_CHANGED, "Registration participant changed", ""),
            NotificationTypeChangeRequest(KEY_PARTICIPANT_REMOVED, "Registration participant removed", ""),
            NotificationTypeChangeRequest(KEY_PARTICIPANT_ACCEPTED, "Registration participant accepted", ""),
            NotificationTypeChangeRequest(KEY_PARTICIPANT_DECLINED, "Registration participant declined", ""),
            NotificationTypeChangeRequest(KEY_PARTICIPANT_REVIEW, "Registration participant review", ""),
            NotificationTypeChangeRequest(KEY_PARTICIPANT_WAITLIST, "Registration participant waitlist", ""),
            NotificationTypeChangeRequest(TicketMailService.KEY_PARTICIPANT_TICKETS, "Registration participant tickets", ""),
        )
    }

    init {
        registrationService.register(this)
    }

    override fun handleCreated(actor: Account, obj: Registration) {
        service.process(
            NotificationEvent(
                KEY_REGISTRATION_CREATED,
                actor,
                obj
            ), getRecipients(actor, obj)
        )
    }


    override fun handleUpdated(actor: Account, obj: Registration) {
        service.process(
            NotificationEvent(
                KEY_REGISTRATION_UPDATED,
                actor,
                obj
            ), getRecipients(actor, obj)
        )
    }

    override fun handleDeleted(actor: Account, obj: Registration) {
        service.process(
            NotificationEvent(
                KEY_REGISTRATION_DELETED,
                actor,
                obj
            ), getRecipients(actor, obj)
        )
    }


    private fun getRecipients(actor: Account, registration: Registration): Collection<AccountInfo> {
        val recipients = mutableSetOf<AccountInfo>()
        val event = eventService.get(registration.eventId)
        if (event != null && actor.id != event.owner.id) {
            recipients.add(event.owner)
        }
        val participants = registrationService.getParticipants(registration.id)
        participants.forEach { recipients.add(it.author) }
        return recipients
    }

    override fun participantCreated(
        actor: Account,
        registration: Registration,
        participant: Participant,
        status: ParticipateStatus
    ) {
        notifyParticipant(actor, registration, participant, status, true)
    }

    override fun participantChanged(
        actor: Account,
        registration: Registration,
        participant: Participant,
        status: ParticipateStatus
    ) {
        notifyParticipant(actor, registration, participant, status, false)
    }

    private fun notifyParticipant(actor: Account, registration: Registration, participant: Participant, status: ParticipateStatus, created: Boolean) {
        val event = eventService.get(registration.eventId)
            ?: return logger.error("Cannot find event for registration ${registration.id}")
        val location =
            getLocation(event, participant) ?: return logger.error("Cannot find location for event ${event.id}")
        val content = RegistrationEventContent(event, registration, participant, location)
        val reviewSent = created && participant.trust == ParticipantTrust.OPEN && sendReview(actor, event, participant)
        if (!reviewSent) {
            service.process(
                NotificationEvent(
                    KEY_PARTICIPANT_CHANGED,
                    actor,
                    content
                ), listOf(event.owner)
            )
        }

        val eventType = when (status) {
            ParticipateStatus.ACCEPTED -> KEY_PARTICIPANT_ACCEPTED
            ParticipateStatus.DECLINED -> KEY_PARTICIPANT_DECLINED
            ParticipateStatus.WAITING_LIST -> KEY_PARTICIPANT_WAITLIST
            ParticipateStatus.WAITING_LIST_DECREASE_SIZE -> KEY_PARTICIPANT_WAITLIST
            else -> null
        }
        if (eventType == null) {
            logger.error("Unconsidered participant status $status")
            return
        }

        val ticketsSent = eventType == KEY_PARTICIPANT_ACCEPTED && ticketMailService.send(actor, event, location, registration, participant)
        val attachment = EventCalendarAttachment.create(event, location)

        service.process(
            NotificationEvent(
                eventType,
                actor,
                content.copy(changeLink = getChangeLink(registration, participant)),
                attachments = listOf(attachment)
            ),
            if (ticketsSent) emptyList() else listOf(participant.author),
        )
    }

    private fun getLocation(event: Event, participant: Participant): Location? {
        val location = eventService.getLocation(event.id) ?: return null
        return if (participant.trust == ParticipantTrust.OPEN) location.hideAddress() else location
    }

    private fun getChangeLink(registration: Registration, participant: Participant) = cancelService.createLink(registration, participant).orEmpty()

    private fun sendReview(actor: Account, event: Event, participant: Participant): Boolean {
        val link = reviewService.createLink(participant) ?: return false
        return service.processPersonal(NotificationEvent(KEY_PARTICIPANT_REVIEW, actor, ParticipantReviewContent(event, participant, link)), event.owner)
    }

    override fun participantTrusted(actor: Account, registration: Registration, participant: Participant) {
        if (participant.waitingList) return
        val event = eventService.get(registration.eventId) ?: return logger.error("Cannot find event for registration ${registration.id}")
        if (event.status != EventStatus.ACTIVE || event.finish.isBefore(timeProvider.now())) return
        val location = getLocation(event, participant) ?: return logger.error("Cannot find location for event ${event.id}")
        if (ticketMailService.send(actor, event, location, registration, participant)) return
        val content = RegistrationEventContent(event, registration, participant, location, changeLink = getChangeLink(registration, participant))
        service.process(NotificationEvent(KEY_PARTICIPANT_ACCEPTED, actor, content, attachments = listOf(EventCalendarAttachment.create(event, location))), listOf(participant.author))
    }

    override fun ticketsIssued(actor: Account, registration: Registration, participant: Participant) {
        val event = eventService.get(registration.eventId) ?: return logger.error("Cannot find event for registration ${registration.id}")
        val location = getLocation(event, participant) ?: return logger.error("Cannot find location for event ${event.id}")
        ticketMailService.send(actor, event, location, registration, participant)
    }

    override fun participantRemoved(actor: Account, registration: Registration, participant: Participant, cancel: ParticipantCancelRequest?) {
        val event = eventService.get(registration.eventId)
            ?: return logger.error("Cannot find event for registration ${registration.id}")
        val location =
            getLocation(event, participant) ?: return logger.error("Cannot find location for event ${event.id}")
        val removedByHost = actor.id == event.owner.id && actor.id != participant.author.id
        val content = RegistrationEventContent(event, registration, participant, location, cancel, removedByHost)

        service.process(
            NotificationEvent(
                KEY_PARTICIPANT_REMOVED,
                actor,
                content
            ), listOf(event.owner)
        )

        if (cancel?.notify == false) return
        service.process(
            NotificationEvent(
                KEY_PARTICIPANT_DECLINED,
                actor,
                content
            ), listOf(participant.author)
        )
    }
}
