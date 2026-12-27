package de.sambalmueslie.openevent.testdata

import de.sambalmueslie.openevent.core.base.address.api.AddressChangeRequest
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteChangeRequest
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account

object SiteTestData {

    fun createRequest(
        name: String = "site",
        description: String = "description",
        status: SiteStatus = SiteStatus.ACTIVE,
        imageUrl: String = "",
        address: AddressChangeRequest = AddressTestData.createRequest(),
    ) = SiteChangeRequest(name, description, status, imageUrl, address)

    fun updateRequest(
        name: String = "site-update",
        description: String = "description-update",
        status: SiteStatus = SiteStatus.ARCHIVED,
        imageUrl: String = "image-update",
        address: AddressChangeRequest = AddressTestData.updateRequest(),
    ) = SiteChangeRequest(name, description, status, imageUrl, address)

    fun create(
        service: SiteCrudService,
        actor: Account,
        request: SiteChangeRequest = createRequest(),
    ): Site = service.create(actor, request)

}
