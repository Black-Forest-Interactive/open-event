package de.sambalmueslie.openevent.testdata

import de.sambalmueslie.openevent.core.base.audience.AudienceCrudService
import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.audience.api.AudienceChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account

object AudienceTestData {

    fun createRequest(name: String = "name", iconUrl: String = "icon-url") =
        AudienceChangeRequest(name, iconUrl)

    fun updateRequest(name: String = "name-update", iconUrl: String = "icon-url-update") =
        AudienceChangeRequest(name, iconUrl)

    fun create(
        service: AudienceCrudService,
        actor: Account,
        request: AudienceChangeRequest = createRequest(),
    ): Audience = service.create(actor, request)

}
