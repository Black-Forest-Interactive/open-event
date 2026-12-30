package de.sambalmueslie.openevent.core.base.appointment

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentInvitation
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.base.appointment.db.AppointmentInvitationData
import de.sambalmueslie.openevent.core.base.appointment.db.AppointmentInvitationRepository
import de.sambalmueslie.openevent.core.base.appointment.db.AppointmentStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import de.sambalmueslie.openevent.infrastructure.time.localToUtc
import de.sambalmueslie.openevent.infrastructure.time.utcToLocal
import de.sambalmueslie.openevent.forEachWithTryCatch
import jakarta.inject.Singleton
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

@Singleton
class AppointmentCrudService(
    private val storage: AppointmentStorage,
    private val invitationRepository: AppointmentInvitationRepository,
    private val timeProvider: TimeProvider,
) : BaseCrudService<Long, Appointment, AppointmentChangeRequest, AppointmentChangeListener>(storage) {

    companion object {
        private const val MAX_LENGTH = 255
        private const val MAX_MESSAGE_LENGTH = 2000
        private const val MAX_REMINDER_DAYS = 7L
        private const val ASK_PAUSE_DAYS = 1L
        private val ASK_AGAIN_TIME = LocalTime.of(9, 0)
        private val REMINDED_ANSWERS = setOf(AppointmentAnswer.YES, AppointmentAnswer.MAYBE)
    }

    fun create(actor: Account, request: AppointmentChangeRequest): Appointment {
        validate(request)
        val result = storage.create(request, actor)
        notifyCreated(actor, result)
        return result
    }

    override fun update(actor: Account, id: Long, request: AppointmentChangeRequest): Appointment {
        val existing = getChangeable(id)
        validate(request, existing)
        val result = storage.update(id, request)
        val moved = existing.start != result.start || existing.finish != result.finish
        if (moved) invitationRepository.reset(id, result.reminder.name, timeProvider.now()) else updateInvitations(existing, result)
        notifyUpdated(actor, result)
        if (moved) notify { it.handleMoved(actor, result) }
        return result
    }

    private fun updateInvitations(existing: Appointment, appointment: Appointment) {
        if (!appointment.maybeAllowed) invitationRepository.resetMaybe(appointment.id)
        if (existing.reminder != appointment.reminder) invitationRepository.updateOpenReminder(appointment.id, appointment.reminder.name)
    }

    fun cancel(actor: Account, id: Long): Appointment {
        getChangeable(id)
        val result = storage.updateStatus(id, AppointmentStatus.CANCELED)
        notifyUpdated(actor, result)
        notify { it.handleCanceled(actor, result) }
        return result
    }

    fun getChangeable(id: Long): Appointment {
        val appointment = storage.get(id) ?: throw InvalidRequestException("Cannot find appointment $id")
        if (!isOpen(appointment)) throw InvalidRequestException("Appointment $id is canceled or has already started")
        return appointment
    }

    fun isOpen(appointment: Appointment): Boolean {
        return appointment.status == AppointmentStatus.ACTIVE && appointment.start.isAfter(timeProvider.localNow())
    }

    fun getInvitations(appointments: List<Appointment>): Map<Long, List<AppointmentInvitation>> {
        if (appointments.isEmpty()) return emptyMap()
        return invitationRepository.findByAppointmentIdIn(appointments.map { it.id }.toSet()).map { it.convert() }.groupBy { it.appointmentId }
    }

    fun getInvitations(appointment: Appointment): List<AppointmentInvitation> {
        return getInvitations(listOf(appointment))[appointment.id].orEmpty()
    }

    fun getInvitation(token: String): AppointmentInvitation? = invitationRepository.findByToken(token)?.convert()

    fun getTokens(appointment: Appointment): Map<Long, String> = getTokens(listOf(appointment))

    fun getTokens(appointments: List<Appointment>): Map<Long, String> {
        if (appointments.isEmpty()) return emptyMap()
        val starts = appointments.associate { it.id to it.start }
        return invitationRepository.findByAppointmentIdIn(starts.keys).sortedBy { starts[it.appointmentId] }.associate { it.accountId to it.token }
    }

    fun invite(actor: Account, appointment: Appointment, accountIds: Set<Long>) {
        notifyInvited(actor, appointment, addInvitations(appointment, accountIds))
    }

    fun notifyInvited(actor: Account, appointment: Appointment, accountIds: Set<Long>) {
        if (accountIds.isNotEmpty()) notify { it.handleInvited(actor, appointment, accountIds) }
    }

    fun addInvitations(appointment: Appointment, accountIds: Set<Long>): Set<Long> {
        val added = accountIds - getInvitations(appointment).map { it.accountId }.toSet()
        if (added.isEmpty()) return added
        invitationRepository.saveAll(added.map { AppointmentInvitationData(appointment.id, it, AppointmentAnswer.OPEN, null, appointment.reminder, timeProvider.now(), null, UUID.randomUUID().toString()) })
        return added
    }

    fun revoke(appointment: Appointment, accountIds: Set<Long>) {
        if (accountIds.isNotEmpty()) invitationRepository.deleteByAppointmentIdAndAccountIdIn(appointment.id, accountIds)
    }

    fun answer(actor: Account, id: Long, request: AppointmentAnswerRequest): AppointmentInvitation? {
        val existing = invitationRepository.findByAppointmentIdAndAccountId(id, actor.id) ?: return null
        val appointment = getChangeable(id)
        if (request.answer == AppointmentAnswer.MAYBE && !appointment.maybeAllowed) throw InvalidRequestException("Appointment $id can only be accepted or declined")
        val answered = if (request.answer == AppointmentAnswer.OPEN) null else timeProvider.now()
        val reminder = request.reminder ?: existing.reminder
        invitationRepository.updateAnswer(id, actor.id, request.answer.name, answered, reminder.name)
        val result = AppointmentInvitation(id, actor.id, request.answer, answered, reminder, existing.askedAgain)
        if (request.answer != existing.answer) notify { it.handleAnswered(actor, appointment, result) }
        return result
    }

    fun getAskable(invitations: List<AppointmentInvitation>): List<AppointmentInvitation> {
        val limit = getAskLimit()
        return invitations.filter { it.answer == AppointmentAnswer.OPEN && it.asked?.isBefore(limit) != false }
    }

    fun ask(actor: Account, id: Long) {
        ask(actor, getChangeable(id), getAskLimit())
    }

    fun askAgain(actor: Account) {
        val now = timeProvider.localNow()
        val today = now.toLocalDate()
        storage.getAskAgain(today, today.plusDays(1)).filter { isOpen(it) }.forEachWithTryCatch { appointment ->
            val due = appointment.respondUntil?.minusDays(1)?.atTime(ASK_AGAIN_TIME)
            if (due != null && !due.isAfter(now)) ask(actor, appointment, minOf(due.localToUtc(), getAskLimit()))
        }
    }

    private fun ask(actor: Account, appointment: Appointment, limit: LocalDateTime) {
        val asked = markAsked(actor, appointment, limit)
        if (asked.isNotEmpty()) notify { it.handleAsked(actor, appointment, asked) }
    }

    fun markAsked(actor: Account, appointment: Appointment, excluded: Set<Long>): Set<Long> = markAsked(actor, appointment, getAskLimit(), excluded)

    private fun markAsked(actor: Account, appointment: Appointment, limit: LocalDateTime, excluded: Set<Long> = emptySet()): Set<Long> {
        val now = timeProvider.now()
        return getInvitations(appointment).map { it.accountId }
            .filter { it != actor.id && it !in excluded && invitationRepository.markAsked(appointment.id, it, now, limit) > 0 }.toSet()
    }

    private fun getAskLimit() = timeProvider.now().minusDays(ASK_PAUSE_DAYS)

    fun remind(actor: Account) {
        val now = timeProvider.localNow()
        val appointments = storage.getStarting(now, now.plusDays(MAX_REMINDER_DAYS)).filter { isOpen(it) }
        val invitations = getInvitations(appointments)
        appointments.forEachWithTryCatch { appointment ->
            val reminded = invitations[appointment.id].orEmpty().filter { isReminderDue(appointment, it, now) }.map { it.accountId }
                .filter { invitationRepository.markReminded(appointment.id, it, timeProvider.now()) > 0 }.toSet()
            if (reminded.isNotEmpty()) notify { it.handleReminded(actor, appointment, reminded) }
        }
    }

    private fun isReminderDue(appointment: Appointment, invitation: AppointmentInvitation, now: LocalDateTime): Boolean {
        val answered = invitation.answered?.utcToLocal() ?: return false
        val due = invitation.reminder.getDue(appointment.start) ?: return false
        return invitation.answer in REMINDED_ANSWERS && !due.isAfter(now) && !answered.isAfter(due)
    }

    fun validate(request: AppointmentChangeRequest, existing: Appointment? = null) {
        isValid(request)
        if (request.respondUntil != existing?.respondUntil && request.respondUntil?.isBefore(timeProvider.localNow().toLocalDate()) == true) {
            throw InvalidRequestException("Answers must not be due in the past")
        }
    }

    override fun isValid(request: AppointmentChangeRequest) {
        if (request.title.isBlank()) throw InvalidRequestException("Title cannot be blank")
        if (request.title.length > MAX_LENGTH) throw InvalidRequestException("Title is too long")
        if (request.location.length > MAX_LENGTH) throw InvalidRequestException("Location is too long")
        if (request.message.length > MAX_MESSAGE_LENGTH) throw InvalidRequestException("Message is too long")
        if (!request.finish.isAfter(request.start)) throw InvalidRequestException("Finish must be after start")
        if (!request.start.isAfter(timeProvider.localNow())) throw InvalidRequestException("Start must be in the future")
        if (request.needed != null && request.needed < 1) throw InvalidRequestException("Needed must be positive")
        if (request.respondUntil?.isAfter(request.start.toLocalDate()) == true) throw InvalidRequestException("Answers must be due before the start")
        if (request.askAgain && request.respondUntil == null) throw InvalidRequestException("Asking again needs a date for the answers")
    }
}
