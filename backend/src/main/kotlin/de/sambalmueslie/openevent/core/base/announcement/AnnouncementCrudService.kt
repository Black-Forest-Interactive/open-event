package de.sambalmueslie.openevent.core.base.announcement


import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.announcement.api.AnnouncementChangeRequest
import de.sambalmueslie.openevent.core.base.announcement.db.AnnouncementStorage
import de.sambalmueslie.openevent.core.base.announcement.db.AnnouncementStorageService.Companion.AUTHOR_REFERENCE
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class AnnouncementCrudService(
    private val storage: AnnouncementStorage
) : BaseCrudService<Long, Announcement, AnnouncementChangeRequest, AnnouncementChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(AnnouncementCrudService::class.java)
    }

    fun create(author: Account, request: AnnouncementChangeRequest): Announcement {
        return create(author, request, mapOf(Pair(AUTHOR_REFERENCE, author)))
    }

    override fun isValid(request: AnnouncementChangeRequest) {
        if (request.subject.isBlank()) throw InvalidRequestException("Subject cannot be blank")
    }
}
