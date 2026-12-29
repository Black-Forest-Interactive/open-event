package de.sambalmueslie.openevent.infrastructure.mail

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.infrastructure.mail.api.Attachment
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailJobStatus
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.db.MailAttachmentRepository
import de.sambalmueslie.openevent.infrastructure.mail.db.MailJobContentRepository
import io.micronaut.data.model.Pageable
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class MailAttachmentTest : TimeBasedTest() {

    @Inject
    lateinit var service: MailService

    @Inject
    lateinit var attachmentService: MailAttachmentService

    @Inject
    lateinit var repository: MailAttachmentRepository

    @Inject
    lateinit var contentRepository: MailJobContentRepository

    private val sent = mutableListOf<Mail>()

    private fun send(): List<Long> {
        val mail = Mail("Plan ${System.nanoTime()}", null, "text", attachments = mutableListOf(Attachment("plan.pdf", byteArrayOf(1, 2, 3), "application/pdf")))
        service.send(mail, listOf("a", "b", "c").map { MailParticipant(it, "$it@test.de") }, emptyList(), single = true)
        return service.getJobs(mail.subject, null, Pageable.from(0, 10)).content.map { it.id }
    }

    @Test
    fun attachmentIsStoredOnceForAllRecipients() {
        every { mailClient.send(capture(sent), any(), any(), any()) } returns true
        val before = repository.count()
        val jobs = send()
        assertEquals(Pair(3, before + 1), Pair(jobs.size, repository.count()))
        assertTrue(jobs.all { contentRepository.findByJobId(it)!!.mail.attachments.single().data.isEmpty() })

        service.processNewJobs()
        assertEquals(3, sent.size)
        assertTrue(sent.all { it.attachments.single().data.contentEquals(byteArrayOf(1, 2, 3)) })
    }

    @Test
    fun attachmentIsDeletedAfterThirtyDays() {
        every { mailClient.send(capture(sent), any(), any(), any()) } returns true
        send()
        val stored = repository.count()
        every { provider.now() } returns timestamp.plusDays(30)
        attachmentService.cleanup()
        assertEquals(stored, repository.count())
        every { provider.now() } returns timestamp.plusDays(30).plusSeconds(1)
        attachmentService.cleanup()
        assertEquals(0, repository.count())
        service.processNewJobs()
        assertTrue(sent.isEmpty())
        every { provider.now() } returns timestamp
    }
}
