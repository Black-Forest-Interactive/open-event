package de.sambalmueslie.openevent.core.module.group.mail

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentService
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailOption
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailRequest
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailResult
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailTarget
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import jakarta.inject.Singleton

@Singleton
class GroupMailService(
    private val memberService: MemberCrudService,
    private val groupAppointmentService: GroupAppointmentService,
    private val appointmentService: AppointmentCrudService,
    private val accountService: AccountCrudService,
    private val attachmentConverter: GroupMailAttachmentConverter,
    private val mailSender: MailSender,
) {

    companion object {
        private const val MAX_SUBJECT_LENGTH = 200
        private const val MAX_MESSAGE_LENGTH = 5000
        private val LINE_BREAKS = Regex("[\\r\\n]+")
    }

    fun getOptions(account: Account, group: Group, appointmentId: Long?): List<GroupMailOption> {
        val options = listOf(GroupMailTarget.ALL, GroupMailTarget.LEADERS)
            .map { GroupMailOption(it, getRecipients(account, group, it, null).size) }
        val appointment = findAppointment(group, appointmentId) ?: return options
        val (id, title, start) = appointment.appointment.let { Triple(it.id, it.title, it.start) }
        return options + listOf(GroupMailTarget.INVITED, GroupMailTarget.ACCEPTED, GroupMailTarget.OPEN)
            .map { GroupMailOption(it, getRecipients(account, group, it, appointment).size, id, title, start) }
    }

    fun send(actor: Account, group: Group, request: GroupMailRequest): GroupMailResult {
        val subject = request.subject.replace(LINE_BREAKS, " ").trim()
        val message = request.message.trim()
        validate(subject, message)
        val attachments = attachmentConverter.convert(request.attachments)
        val sender = accountService.getInfo(actor)
        if (sender.email.isBlank()) throw InvalidRequestException("Sender has no email address")
        val appointment = request.appointmentId?.let { groupAppointmentService.get(group, it) }
        val recipients = getRecipients(actor, group, request.target, appointment)
        if (recipients.isEmpty()) throw InvalidRequestException("Nobody can be reached")
        val replyTo = MailParticipant(sender.getTitle(), sender.email)
        val mail = Mail(subject, null, createText(message, sender, group), attachments = attachments, replyTo = replyTo)
        val to = recipients.map { MailParticipant(it.getTitle(), it.email) }
        mailSender.send(mail, if (request.copy) to + replyTo else to, single = true)
        return GroupMailResult(recipients.size)
    }

    private fun validate(subject: String, message: String) {
        if (subject.isBlank()) throw InvalidRequestException("Subject cannot be blank")
        if (subject.length > MAX_SUBJECT_LENGTH) throw InvalidRequestException("Subject is too long")
        if (message.isBlank()) throw InvalidRequestException("Message cannot be blank")
        if (message.length > MAX_MESSAGE_LENGTH) throw InvalidRequestException("Message is too long")
    }

    private fun createText(message: String, sender: AccountInfo, group: Group): String {
        val name = sender.getTitle()
        return "$message\n\n-- \n$name hat diese Nachricht über die Gruppe „${group.title}“ geschickt. Antworten gehen direkt an $name."
    }

    private fun findAppointment(group: Group, id: Long?): GroupAppointment? {
        if (id != null) return groupAppointmentService.get(group, id)
        return groupAppointmentService.getUpcoming(group).firstOrNull { appointmentService.isOpen(it.appointment) }
    }

    private fun getRecipients(actor: Account, group: Group, target: GroupMailTarget, appointment: GroupAppointment?): List<AccountInfo> {
        val accountIds = when (target) {
            GroupMailTarget.ALL -> getMembers(group)
            GroupMailTarget.LEADERS -> getMembers(group) { it != MemberRole.MEMBER }
            GroupMailTarget.INVITED -> getInvited(appointment)
            GroupMailTarget.ACCEPTED -> getInvited(appointment) { it == AppointmentAnswer.YES }
            GroupMailTarget.OPEN -> getInvited(appointment) { it == AppointmentAnswer.OPEN }
        }
        return accountIds.filter { it != actor.id }
            .mapNotNull { accountService.get(it) }
            .map { accountService.getInfo(it) }
            .filter { it.email.isNotBlank() }
    }

    private fun getMembers(group: Group, matches: (MemberRole) -> Boolean = { true }): List<Long> {
        return memberService.get(group).filter { it.status == MemberStatus.ACTIVE && matches(it.role) }.map { it.accountId }
    }

    private fun getInvited(appointment: GroupAppointment?, matches: (AppointmentAnswer) -> Boolean = { true }): List<Long> {
        if (appointment == null) throw InvalidRequestException("Cannot find appointment")
        return appointmentService.getInvitations(appointment.appointment).filter { matches(it.answer) }.map { it.accountId }
    }
}
