package de.sambalmueslie.openevent.core.module.site.venue.layout.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class VenueLayoutConverter : DataObjectConverter<VenueLayout, VenueLayoutData> {
    override fun convert(obj: VenueLayoutData): VenueLayout {
        return obj.convert()
    }

    override fun convert(objs: List<VenueLayoutData>): List<VenueLayout> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<VenueLayoutData>): Page<VenueLayout> {
        return page.map { convert(it) }
    }
}
