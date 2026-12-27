package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.site.SiteChangeListener
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.context.annotation.Context

@Context
class EventVenueSiteHandler(
    siteService: SiteCrudService,
    private val service: EventVenueService,
) : SiteChangeListener {

    init {
        siteService.register(this)
    }

    override fun handleUpdated(actor: Account, obj: Site) {
        service.updateLocations(actor, obj)
    }
}
