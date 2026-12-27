package de.sambalmueslie.openevent.core.module.site.venue.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class VenueConverter : DataObjectConverter<Venue, VenueData> {
    override fun convert(obj: VenueData): Venue {
        return obj.convert()
    }

    override fun convert(objs: List<VenueData>): List<Venue> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<VenueData>): Page<Venue> {
        return page.map { convert(it) }
    }
}
