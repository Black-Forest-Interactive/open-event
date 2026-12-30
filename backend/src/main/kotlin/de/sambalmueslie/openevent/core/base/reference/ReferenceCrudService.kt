package de.sambalmueslie.openevent.core.base.reference

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.base.reference.db.ReferenceStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import java.net.URI

@Singleton
class ReferenceCrudService(
    storage: ReferenceStorage
) : BaseCrudService<Long, Reference, ReferenceChangeRequest, ReferenceChangeListener>(storage) {

    companion object {
        private const val MAX_TITLE_LENGTH = 255
        private const val MAX_SECTION_LENGTH = 255
        private const val MAX_DESCRIPTION_LENGTH = 255
        private const val MAX_URL_LENGTH = 2000
    }

    override fun isValid(request: ReferenceChangeRequest) {
        if (request.title.isBlank()) throw InvalidRequestException("Title cannot be blank")
        if (request.title.length > MAX_TITLE_LENGTH) throw InvalidRequestException("Title is too long")
        if (request.section.length > MAX_SECTION_LENGTH) throw InvalidRequestException("Section is too long")
        if (request.description.length > MAX_DESCRIPTION_LENGTH) throw InvalidRequestException("Description is too long")
        if (request.url.length > MAX_URL_LENGTH) throw InvalidRequestException("Url is too long")
        val uri = runCatching { URI(request.url) }.getOrNull()
        if (uri?.scheme != "https" || uri.host.isNullOrBlank()) throw InvalidRequestException("Url is not valid")
    }
}
