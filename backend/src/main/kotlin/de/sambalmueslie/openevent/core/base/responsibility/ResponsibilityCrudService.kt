package de.sambalmueslie.openevent.core.base.responsibility

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.core.base.responsibility.db.ResponsibilityStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton

@Singleton
class ResponsibilityCrudService(
    storage: ResponsibilityStorage,
) : BaseCrudService<Long, Responsibility, ResponsibilityChangeRequest, ResponsibilityChangeListener>(storage) {

    companion object {
        private const val MAX_NAME_LENGTH = 255
    }

    override fun isValid(request: ResponsibilityChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.name.length > MAX_NAME_LENGTH) throw InvalidRequestException("Name is too long")
    }
}
