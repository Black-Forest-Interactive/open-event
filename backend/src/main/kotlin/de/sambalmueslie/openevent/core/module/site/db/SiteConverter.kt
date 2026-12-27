package de.sambalmueslie.openevent.core.module.site.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.site.api.Site
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class SiteConverter : DataObjectConverter<Site, SiteData> {
    override fun convert(obj: SiteData): Site {
        return obj.convert()
    }

    override fun convert(objs: List<SiteData>): List<Site> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<SiteData>): Page<Site> {
        return page.map { convert(it) }
    }
}
